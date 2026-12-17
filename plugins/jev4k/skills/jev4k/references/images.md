# Images and Box

Docs: [Images & Box](https://jev4k.com/queries/images/).

Images and the Box question are experimental. Opt in with `@OptIn(ExperimentalJevImages::class)` on the code that
uses them, or for a module with `optIn.add("com.pambrose.jev4k.ExperimentalJevImages")` in Gradle's
`compilerOptions`; without it the code doesn't compile. Java ignores the annotation.

An image goes in the state, an instruction or a criterion as its reference, and `attach` sends its bytes:

<!-- snippet: ImageExamples.kt:state -->
```kotlin
@OptIn(ExperimentalJevImages::class)
suspend fun checkDelivery(jev: JevApi) {
    val door = JevImage.read(Path.of("door-camera.jpg"))       // read now, with a generated reference
    val state = jsonOf(mapOf("door" to door))                  // placed in the state as its reference
    val result =
        jev.query(state) {
            attach(door)                                       // and attached, so its bytes are sent
            noul("person", "Is there a person in `door`?")
            choice("carrying", "What is the person in `door` carrying?") {
                "package" means "A box or parcel."
                "bag" means "A bag of groceries or shopping."
                "nothing" means "Empty hands."
            }
        }
    println(result.noul("person").noul)
}
```

A Box locates something in an image, with each edge as a fraction of the height or width. It always returns a box,
even when the target isn't there, so ask a Noul in the same request:

<!-- snippet: ImageExamples.kt:box -->
```kotlin
@OptIn(ExperimentalJevImages::class)
suspend fun findMug(
    jev: JevApi,
    photo: JevImage,
) {
    val result =
        jev.query(jsonOf(mapOf("photo" to photo))) {
            attach(photo)
            noul("mug_visible", "Is there a coffee mug in `photo`?")  // a Box always returns a box, so ask
            box("mug", "the coffee mug in `photo`")
        }
    if (result.noul("mug_visible").isTrue(threshold = 0.7)) {
        val box = result.box("mug").box                          // edges as fractions of the height and width
        println("mug across ${box.left..box.right} of the width, ${box.top..box.bottom} of the height")
    }
}
```

- **Box needs Jev 1.14 or later:** `jev-latest` (the default) or `jev-1.16.0`.
- **Formats and limits:** PNG or JPEG, up to 16 MiB each; the API wants each side 280 to 1568 pixels. Resize and
  rotate images before sending them.
- **jev4k refuses to send** an attached image that nothing references, a generated reference placed without its image
  attached, or a Box question with no image. Each is a `JevValidationException` before anything is sent.
- **Build an image** with `JevImage.read(path)` (kotlinx-io `Path`, or `java.nio.file.Path` on the JVM) or
  `JevImage.of(bytes)`; from Java, `JevImage.of(Files.readAllBytes(path))`.
