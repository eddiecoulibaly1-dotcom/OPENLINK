package com.openlinkrf.mobile
private var scorePassed = 0
private fun scoreTest(name: String, block: () -> Unit) { try { block(); scorePassed++; println("PASS: $name") } catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e } }
fun main() {
    scoreTest("unvalidated internet never favorable") { val r=NetworkScore.evaluate(false,true,true,50000,10000); check(r.label=="Internet non validé" && r.score in 0..100) }
    scoreTest("validated unmetered wifi high score") { val r=NetworkScore.evaluate(true,true,true,50000,10000); check(r.score==100 && r.label=="Très favorable") }
    scoreTest("metered mobile not scored unmetered") { val r=NetworkScore.evaluate(true,false,false,5000,1000); check(r.score<80 && r.advice.contains("mesuré")) }
    println("$scorePassed NetworkScore cases passed")
}
