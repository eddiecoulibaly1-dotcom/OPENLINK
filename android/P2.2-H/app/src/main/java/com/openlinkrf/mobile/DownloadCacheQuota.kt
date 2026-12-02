package com.openlinkrf.mobile
import java.io.File
data class DownloadQuotaPlan(val allowed:Boolean,val evictFiles:List<File>,val projectedBytes:Long,val projectedCount:Int)
object DownloadCacheQuota {
 const val MAX_CACHE_BYTES=100L*1024*1024
 const val MAX_FILES=10
 const val MAX_ITEM_BYTES=25L*1024*1024
 fun plan(directoryFiles:List<File>,target:File,incomingMaxBytes:Long=MAX_ITEM_BYTES,reservedAdditionalBytes:Long=0L,reservedAdditionalCount:Int=0,protectedTargets:Set<String> = emptySet()):DownloadQuotaPlan {
  if(incomingMaxBytes !in 1..MAX_ITEM_BYTES||reservedAdditionalCount<0)return DownloadQuotaPlan(false,emptyList(),0,0)
  val targetPath=canonicalPath(target)?:return DownloadQuotaPlan(false,emptyList(),0,0)
  val targetDirectory=File(targetPath).parent?:return DownloadQuotaPlan(false,emptyList(),0,0)
  val cached=directoryFiles.filter{file->
   if(!file.isFile||file.extension!="bin")return@filter false
   val path=canonicalPath(file)?:return@filter false
   File(path).parent==targetDirectory
  }
  val targetExisting=cached.firstOrNull{canonicalPath(it)==targetPath}
  var bytes=cached.fold(0L){total,file->saturatedAdd(total,file.length().coerceAtLeast(0L))}
  var count=cached.size
  if(targetExisting!=null)bytes=(bytes-targetExisting.length()).coerceAtLeast(0L) else count+=1
  bytes=saturatedAdd(saturatedAdd(bytes,incomingMaxBytes),reservedAdditionalBytes).coerceAtLeast(0L)
  count+=reservedAdditionalCount
  val victims=mutableListOf<File>()
  val candidates=cached.filter{file->val path=canonicalPath(file);path!=null&&path!=targetPath&&path !in protectedTargets}.sortedBy{it.lastModified()}
  for(candidate in candidates){if(bytes<=MAX_CACHE_BYTES&&count<=MAX_FILES)break;victims+=candidate;bytes=(bytes-candidate.length()).coerceAtLeast(0L);count-=1}
  return DownloadQuotaPlan(bytes<=MAX_CACHE_BYTES&&count<=MAX_FILES,victims,bytes,count)
 }
 private fun canonicalPath(file:File):String?=runCatching{file.canonicalPath}.getOrNull()
 private fun saturatedAdd(a:Long,b:Long):Long=try{Math.addExact(a,b)}catch(_:ArithmeticException){if(b>=0L)Long.MAX_VALUE else Long.MIN_VALUE}
}
