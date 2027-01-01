# 2. Plain Android, no libraries, built by a script

The first version was built where Google's Android build plugin was not available. It uses only what Android
itself provides, in Java 8 without lambdas, because the packaged dex tool cannot convert them for Android 8.

Move to Gradle, and Kotlin if wanted, when the first library is needed, such as on-phone text recognition.
