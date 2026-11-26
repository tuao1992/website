package com.weldrite.tools.sync

import java.io.File
import kotlin.system.exitProcess

private const val USAGE = """Rebuilds the app's bundled content from weldrite.in.

Usage: ./gradlew :tools:content-sync:run [--args="<options>"]
  --check           report what changed on the site; exit 1 if the bundle is stale, write nothing
  --offline         rebuild from the saved API snapshot (after editing curated.json)
  --skip-images     do not download product thumbnails or site images
  --refresh-images  re-download every curated image, even ones already bundled
  --help            show this message"""

fun main(args: Array<String>) {
    val known = setOf("--check", "--offline", "--skip-images", "--refresh-images")
    val unknown = args.filter { it !in known }
    if (unknown.isNotEmpty() || "--help" in args) {
        println(USAGE)
        exitProcess(if ("--help" in args) 0 else ContentSync.EXIT_ERROR)
    }
    val options = Options(
        check = "--check" in args,
        offline = "--offline" in args,
        skipImages = "--skip-images" in args,
        refreshImages = "--refresh-images" in args,
    )
    val code = ContentSync(File("").absoluteFile, Http(), ::println).run(options)
    exitProcess(code)
}
