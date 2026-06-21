// Root build: declare plugin versions once; modules apply what they need.
plugins {
    id("com.android.application") version "8.13.2" apply false
    kotlin("android") version "2.3.20" apply false
    kotlin("plugin.serialization") version "2.3.20" apply false
}
