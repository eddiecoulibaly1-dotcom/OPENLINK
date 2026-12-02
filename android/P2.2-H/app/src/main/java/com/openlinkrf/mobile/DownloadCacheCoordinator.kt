package com.openlinkrf.mobile
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
sealed class DownloadCacheReservationAttempt{
 data class Acquired(val lease:DownloadCacheCoordinator.Lease):DownloadCacheReservationAttempt()
 object Busy:DownloadCacheReservationAttempt()
 data class Rejected(val reason:String):DownloadCacheReservationAttempt()
}
sealed class DownloadCacheCommitResult{
 data class Committed(val evictedFiles:List<File>):DownloadCacheCommitResult()
 data class Rejected(val reason:String,val retryable:Boolean=false):DownloadCacheCommitResult()
}
/** Process-wide quota reservation ledger shared by WorkManager and UIDT. */
object DownloadCacheCoordinator{
 private data class Reservation(val key:String,val directoryPath:String,val targetPath:String,val maximumBytes:Long,val initialBytes:Long,val initialLastModified:Long,val token:Any)
 private data class PendingTotals(val additionalBytes:Long,val additionalCount:Int,val protectedTargets:Set<String>)
 private val lock=ReentrantLock()
 private val reservations=LinkedHashMap<String,Reservation>()
 fun tryReserve(directory:File,target:File,maximumBytes:Long):DownloadCacheReservationAttempt=lock.withLock{
  if(maximumBytes !in 1..DownloadCacheQuota.MAX_ITEM_BYTES)return@withLock DownloadCacheReservationAttempt.Rejected("Plafond de réservation cache invalide.")
  val directoryPath=canonicalPath(directory)?:return@withLock DownloadCacheReservationAttempt.Rejected("Dossier cache non canonicalisable.")
  val targetPath=canonicalPath(target)?:return@withLock DownloadCacheReservationAttempt.Rejected("Destination cache non canonicalisable.")
  if(!directory.isDirectory||!directory.canRead())return@withLock DownloadCacheReservationAttempt.Rejected("Dossier cache absent ou illisible.")
  if(target.extension!="bin"||File(targetPath).parentFile?.let(::canonicalPath)!=directoryPath)return@withLock DownloadCacheReservationAttempt.Rejected("Destination hors du dossier cache autorisé.")
  val key="$directoryPath\u0000$targetPath"
  if(reservations.containsKey(key))return@withLock DownloadCacheReservationAttempt.Busy
  val files=directory.listFiles()?.toList()?:return@withLock DownloadCacheReservationAttempt.Rejected("Impossible de lire le contenu du cache.")
  val existing=files.firstOrNull{it.isFile&&it.extension=="bin"&&canonicalPath(it)==targetPath}
  val initialBytes=existing?.length()?.coerceAtLeast(0L)?:0L
  val totals=pendingTotals(directoryPath,null)
  val plan=DownloadCacheQuota.plan(files,target,maximumBytes,totals.additionalBytes,totals.additionalCount,totals.protectedTargets)
  if(!plan.allowed)return@withLock DownloadCacheReservationAttempt.Rejected("Quota cache insuffisant après prise en compte des transferts déjà réservés.")
  val token=Any()
  reservations[key]=Reservation(key,directoryPath,targetPath,maximumBytes,initialBytes,existing?.lastModified()?:0L,token)
  DownloadCacheReservationAttempt.Acquired(Lease(key,token))
 }
 class Lease internal constructor(internal val key:String,internal val token:Any):AutoCloseable{
  private val closed=AtomicBoolean(false)
  fun commit(actualBytes:Long,onEvict:(File)->Unit={}):DownloadCacheCommitResult{
   if(closed.get())return DownloadCacheCommitResult.Rejected("Réservation cache déjà fermée.")
   return commitReservation(this,actualBytes,onEvict)
  }
  internal fun markCommitted(){closed.set(true)}
  internal fun isClosed()=closed.get()
  override fun close(){if(closed.compareAndSet(false,true))release(this)}
 }
 private fun commitReservation(lease:Lease,actualBytes:Long,onEvict:(File)->Unit):DownloadCacheCommitResult=lock.withLock{
  val r=reservations[lease.key]?:return@withLock DownloadCacheCommitResult.Rejected("Réservation cache expirée.")
  if(r.token!==lease.token||lease.isClosed())return@withLock DownloadCacheCommitResult.Rejected("Réservation cache non propriétaire.")
  if(actualBytes !in 1..r.maximumBytes)return@withLock DownloadCacheCommitResult.Rejected("Taille finale hors du plafond réservé.")
  val directory=File(r.directoryPath);val target=File(r.targetPath)
  val files=directory.listFiles()?.toList()?:return@withLock DownloadCacheCommitResult.Rejected("Impossible de relire le cache avant validation.",true)
  val totals=pendingTotals(r.directoryPath,r.key)
  val plan=DownloadCacheQuota.plan(files,target,actualBytes,totals.additionalBytes,totals.additionalCount,totals.protectedTargets)
  if(!plan.allowed)return@withLock DownloadCacheCommitResult.Rejected("Le quota cache a changé pendant le transfert; validation différée.")
  val evicted=mutableListOf<File>()
  for(victim in plan.evictFiles){
   if(victim.exists()&&!victim.delete())return@withLock DownloadCacheCommitResult.Rejected("Impossible d'évincer un ancien fichier du cache.",true)
   try{onEvict(victim)}catch(_:Exception){return@withLock DownloadCacheCommitResult.Rejected("Nettoyage des métadonnées d'éviction impossible.",true)}
   evicted+=victim
  }
  reservations.remove(r.key);lease.markCommitted();DownloadCacheCommitResult.Committed(evicted)
 }
 private fun pendingTotals(directoryPath:String,excludedKey:String?):PendingTotals{
  var bytes=0L;var count=0;val protected=linkedSetOf<String>()
  reservations.values.forEach{r->
   if(r.directoryPath!=directoryPath||r.key==excludedKey)return@forEach
   protected+=r.targetPath
   val current=File(r.targetPath);val exists=current.isFile
   val currentBytes=if(exists)current.length().coerceAtLeast(0L)else 0L
   val modified=if(exists)current.lastModified()else 0L
   val replaced=exists&&(r.initialBytes==0L||currentBytes!=r.initialBytes||modified!=r.initialLastModified)
   val baseline=when{replaced->currentBytes;exists->r.initialBytes;else->0L}
   bytes=saturatedAdd(bytes,r.maximumBytes-baseline)
   if(!exists)count+=1
  }
  return PendingTotals(bytes,count,protected)
 }
 private fun release(lease:Lease)=lock.withLock{if(reservations[lease.key]?.token===lease.token)reservations.remove(lease.key)}
 private fun canonicalPath(file:File):String?=runCatching{file.canonicalPath}.getOrNull()
 private fun saturatedAdd(a:Long,b:Long):Long=try{Math.addExact(a,b)}catch(_:ArithmeticException){if(b>=0L)Long.MAX_VALUE else Long.MIN_VALUE}
}
