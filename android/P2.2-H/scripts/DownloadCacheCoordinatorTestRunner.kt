package com.openlinkrf.mobile
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
private var passed=0
private fun test(name:String,block:(File)->Unit){val d=Files.createTempDirectory("openlink-cache-coordinator-case-").toFile();try{block(d);passed++;println("PASS: $name")}catch(e:Throwable){System.err.println("FAIL: "+name);throw e}finally{d.deleteRecursively()}}
private fun file(d:File,n:String,b:Long,a:Long=1L):File{val f=File(d,n);RandomAccessFile(f,"rw").use{it.setLength(b)};f.setLastModified(a);return f}
private fun partial(d:File,n:String,b:Long,a:Long=1L)=file(d,".$n.resume.part",b,a)
private fun reserve(d:File,t:File,b:Long):DownloadCacheCoordinator.Lease=(DownloadCacheCoordinator.tryReserve(d,t,b) as? DownloadCacheReservationAttempt.Acquired)?.lease?:error("Cache reservation was not acquired")
fun main(){
 test("concurrent reservations account for the shared 100 MiB quota"){d->val leases=(0 until 4).map{reserve(d,File(d,"slot$it.bin"),25L*1024*1024)};check(DownloadCacheCoordinator.tryReserve(d,File(d,"slot4.bin"),25L*1024*1024) is DownloadCacheReservationAttempt.Rejected);leases.first().close();reserve(d,File(d,"slot4.bin"),25L*1024*1024).close();leases.drop(1).forEach{it.close()}}
 test("same destination cannot be reserved twice"){d->val t=File(d,"same.bin");val held=reserve(d,t,1024L);check(DownloadCacheCoordinator.tryReserve(d,t,2048L)===DownloadCacheReservationAttempt.Busy);held.close()}
 test("existing target replacement reserves only its growth"){d->val t=file(d,"replace.bin",20L*1024*1024);file(d,"other.bin",70L*1024*1024,2L);reserve(d,t,25L*1024*1024).close()}
 test("active target is protected while another transfer commits eviction"){d->val protected=file(d,"protected.bin",25L*1024*1024,0L);val oldest=file(d,"oldest.bin",25L*1024*1024,1L);file(d,"middle.bin",25L*1024*1024,2L);file(d,"newest.bin",25L*1024*1024,3L);val held=reserve(d,protected,25L*1024*1024);val target=File(d,"incoming.bin");val incoming=reserve(d,target,25L*1024*1024);file(d,target.name,25L*1024*1024,4L);check(incoming.commit(25L*1024*1024) is DownloadCacheCommitResult.Committed);check(protected.exists()&&!oldest.exists());check(d.listFiles()?.filter{it.isFile&&it.extension=="bin"}?.sumOf{it.length()}==DownloadCacheQuota.MAX_CACHE_BYTES);held.close()}
 test("release without commit frees the reservation"){d->val leases=(0 until 4).map{reserve(d,File(d,"release$it.bin"),25L*1024*1024)};check(DownloadCacheCoordinator.tryReserve(d,File(d,"blocked.bin"),1L) is DownloadCacheReservationAttempt.Rejected);leases[2].close();reserve(d,File(d,"available.bin"),25L*1024*1024).close();leases.filterIndexed{i,_->i!=2}.forEach{it.close()}}
 test("target outside cache directory is rejected"){d->val outside=File(d.parentFile,"outside-openlink-"+System.nanoTime()+".bin");check(DownloadCacheCoordinator.tryReserve(d,outside,1024L) is DownloadCacheReservationAttempt.Rejected)}
 test("commit rejects bytes beyond the reserved maximum"){d->val lease=reserve(d,File(d,"cap.bin"),1024L);check(lease.commit(1025L) is DownloadCacheCommitResult.Rejected);lease.close()}
 test("same-target reservation remains exclusive across threads"){d->val t=File(d,"thread.bin");val held=reserve(d,t,1024L);val ex=Executors.newSingleThreadExecutor();try{val result=ex.submit<DownloadCacheReservationAttempt>{DownloadCacheCoordinator.tryReserve(d,t,1024L)}.get(2,TimeUnit.SECONDS);check(result===DownloadCacheReservationAttempt.Busy)}finally{held.close();ex.shutdownNow()}}
 test("external symlink is never selected for cache eviction"){d->val outside=file(d.parentFile,"outside-cache-"+System.nanoTime(),1L);try{val link=File(d,"external-link.bin");Files.createSymbolicLink(link.toPath(),outside.toPath());val ordinary=(0 until 10).map{file(d,"ordinary$it.bin",1L,it.toLong()+1L)};val plan=DownloadCacheQuota.plan(ordinary+link,File(d,"new.bin"),1L);check(plan.allowed&&link !in plan.evictFiles)}finally{outside.delete()}}
 test("orphan partial payloads count against shared reservations"){d->(0 until 4).forEach{partial(d,"orphan$it.bin",25L*1024*1024,it.toLong())};check(DownloadCacheCoordinator.tryReserve(d,File(d,"new.bin"),1L) is DownloadCacheReservationAttempt.Rejected)}
 println("DownloadCacheCoordinatorTestRunner: $passed/10 PASS")
}
