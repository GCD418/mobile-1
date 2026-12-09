package gcd.testing.firstproject

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun currentEpochMillis(): Long
