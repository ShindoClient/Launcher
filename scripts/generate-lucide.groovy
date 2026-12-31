#!/usr/bin/env groovy
// Installs or updates the Lucide icon font and generates the Kotlin mapping (Lucide.kt).
//
// Source: the "lucide-font-<version>.zip" asset of the GitHub releases
// (https://github.com/lucide-icons/lucide), which ships lucide.ttf,
// codepoints.json (icon name -> code point) and info.json (icons present in the font).
//
// Usage (from the project root, only needs Groovy):
//   groovy scripts/generate-lucide.groovy
//   groovy scripts/generate-lucide.groovy --check
//   groovy scripts/generate-lucide.groovy --force
//   groovy scripts/generate-lucide.groovy --version 1.87.0
//   groovy scripts/generate-lucide.groovy --zip path/to.zip --version 1.87.0
//   groovy scripts/generate-lucide.groovy --package com.acme.app.ui.icons
//
// Files written:
//   src/main/resources/fonts/lucide.ttf
//   src/main/resources/fonts/lucide-codepoints.json
//   src/main/resources/licenses/lucide.txt
//   src/main/kotlin/<package>/Lucide.kt

import groovy.json.JsonOutput
import groovy.json.JsonSlurper

import java.nio.file.Files
import java.util.zip.ZipFile

def REPOSITORY = 'https://github.com/lucide-icons/lucide'
def RAW = 'https://raw.githubusercontent.com/lucide-icons/lucide'

def fail = { String message ->
    System.err.println(message)
    System.exit(1)
}

def options = [:]
def flags = [] as Set

for (int i = 0; i < args.length; i++) {
    if (args[i] in ['--check', '--force']) {
        flags << args[i]
    } else if (args[i] in ['--version', '--zip', '--package'] && i + 1 < args.length) {
        options[args[i]] = args[++i]
    } else {
        fail("Unexpected argument: ${args[i]}")
    }
}

def projectDir = new File('.').canonicalFile
def gradleProperties = new File(projectDir, 'gradle.properties')

if (!gradleProperties.exists()) {
    fail('Run this script from the project root (gradle.properties not found).')
}

if (options['--zip'] && !options['--version']) {
    fail('--zip also needs --version.')
}

def properties = new Properties()
gradleProperties.withInputStream { properties.load(it) }

def kotlinPackage = options['--package'] ?: "${properties.getProperty('app.group')}.ui.icons"

def resources = new File(projectDir, 'src/main/resources')
def fontFile = new File(resources, 'fonts/lucide.ttf')
def codePointsFile = new File(resources, 'fonts/lucide-codepoints.json')
def licenseFile = new File(resources, 'licenses/lucide.txt')

def kotlinFile = new File(
    projectDir,
    "src/main/kotlin/${kotlinPackage.replace('.', '/')}/Lucide.kt"
)

def open = { String url, boolean followRedirects ->
    HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection()
    connection.instanceFollowRedirects = followRedirects
    connection.connectTimeout = 15000
    connection.readTimeout = 60000
    connection.setRequestProperty('User-Agent', 'lucide')
    connection
}

// Resolve the latest release without using the GitHub API.
// releases/latest redirects to releases/tag/<version>.
def latestVersion = {
    def connection = open("${REPOSITORY}/releases/latest", false)

    try {
        def status = connection.responseCode
        def location = connection.getHeaderField('Location')
        def match = location =~ '/releases/tag/v?([0-9][^/?#]*)$'

        if (!match.find()) {
            fail("Could not find the latest release (HTTP ${status}, Location: ${location}).")
        }

        match.group(1)
    } finally {
        connection.disconnect()
    }
}

def download = { String url, File target ->
    def connection = open(url, true)

    try {
        if (connection.responseCode != 200) {
            throw new IOException("HTTP ${connection.responseCode} for ${url}")
        }

        connection.inputStream.withStream { input ->
            target.withOutputStream { output -> output << input }
        }
    } finally {
        connection.disconnect()
    }

    target
}

def installedText = kotlinFile.exists() ? kotlinFile.getText('UTF-8') : ''

def installedMatch = installedText =~ /const val VERSION = "([^"]+)"/
def installed = installedMatch.find() ? installedMatch.group(1) : null

def version = options['--version'] ?: latestVersion()

def complete = [
    fontFile,
    codePointsFile,
    licenseFile,
    kotlinFile
].every { it.exists() }

def upToDate = installed == version && complete

if (flags.contains('--check')) {
    println(
        upToDate
            ? "Lucide ${version} is up to date."
            : "Lucide update available: ${installed ?: 'not installed'} -> ${version}"
    )
    return
}

if (upToDate && !flags.contains('--force')) {
    println "Lucide ${version} is already installed. Use --force to regenerate."
    return
}

def temp = Files.createTempDirectory('lucide-static').toFile()
temp.deleteOnExit()

File zip

if (options['--zip']) {
    zip = new File(options['--zip']).canonicalFile

    if (!zip.exists()) {
        fail("Zip not found: ${zip}")
    }
} else {
    println "Downloading Lucide ${version}..."

    try {
        zip = download(
            "${REPOSITORY}/releases/download/${version}/lucide-font-${version}.zip",
            new File(temp, 'lucide-font.zip')
        )
    } catch (IOException e) {
        fail(
            "Download failed: ${e.message}\n" +
                "A brand new release may not have its assets uploaded yet."
        )
    }
}

// Extract only the expected files.
// ZIP entry paths are never trusted.
def extracted = [:]

new ZipFile(zip).withCloseable { archive ->
    ['lucide.ttf', 'codepoints.json', 'info.json'].each { name ->
        def entry = archive.entries().toList().find {
            !it.directory && it.name.tokenize('/').last() == name
        }

        if (entry == null) {
            throw new IllegalStateException("Missing ${name} in ${zip.name}")
        }

        def target = new File(temp, name)

        archive.getInputStream(entry).withStream { input ->
            target.withOutputStream { output -> output << input }
        }

        extracted[name] = target
    }
}

// Download the license.
// Keep the existing license if GitHub temporarily fails.
def license = new File(temp, 'LICENSE')

try {
    download("${RAW}/${version}/LICENSE", license)
} catch (IOException e) {
    if (!licenseFile.exists()) {
        fail("Could not download the license: ${e.message}")
    }

    println "Warning: could not download the license, keeping the current one (${e.message})."
    license = null
}

// Resolve the available glyphs.
def json = new JsonSlurper()

Map<String, Integer> allCodePoints =
    json.parse(extracted['codepoints.json'], 'UTF-8') as Map<String, Integer>

Set<String> inFont =
    (json.parse(extracted['info.json'], 'UTF-8') as Map<String, Object>).keySet()

def codePoints = new TreeMap<String, Integer>()

inFont.each { String name ->
    if (!allCodePoints.containsKey(name)) {
        throw new IllegalStateException(
            "info.json lists '${name}' but codepoints.json does not"
        )
    }

    codePoints[name] = allCodePoints[name]
}

def skipped = allCodePoints.keySet()
    .findAll { !inFont.contains(it) }
    .sort()

// Generate Kotlin constant names.
def pascal = { String name ->
    name.split('-').collect { it.capitalize() }.join('')
}

def constants = new TreeMap<String, Integer>()

codePoints.keySet().sort().each { name ->
    def codePoint = codePoints[name]
    def constant = pascal(name)

    if (!Character.isLetter(constant.charAt(0))) {
        throw new IllegalStateException(
            "Kotlin name ${constant} does not start with a letter"
        )
    }

    if (constants.containsKey(constant)) {
        if (constants[constant] != codePoint) {
            throw new IllegalStateException(
                "'${name}' and another icon map to ${constant} with different glyphs"
            )
        }

        return
    }

    constants[constant] = codePoint
}

// Generate Lucide.kt.
def kotlin = new StringBuilder()

kotlin << "package ${kotlinPackage}\n\n"
kotlin << "object Lucide {\n"
kotlin << "    const val VERSION = \"${version}\"\n\n"

constants.each { constant, codePoint ->
    kotlin << "    val ${constant} = LucideGlyph(${String.format('0x%04X', codePoint)})\n"
}

kotlin << "}\n"

// Everything is downloaded and validated at this point.
// Only now modify the project files.
[
    fontFile,
    codePointsFile,
    licenseFile,
    kotlinFile
].each {
    it.parentFile.mkdirs()
}

fontFile.bytes = extracted['lucide.ttf'].bytes

codePointsFile.setText(
    JsonOutput.toJson(codePoints) + '\n',
    'UTF-8'
)

if (license != null) {
    licenseFile.bytes = license.bytes
}

kotlinFile.setText(kotlin.toString(), 'UTF-8')

// Compare with the previously installed constants.
def previous = (installedText =~ /val (\w+)\b/)
    .collect { it[1] }
    .findAll { it != 'VERSION' } as Set

println(
    "Lucide ${installed ?: '(none)'} -> ${version}: " +
        "${constants.size()} Kotlin constants from ${codePoints.size()} names " +
        "(${new HashSet(codePoints.values()).size()} distinct glyphs)"
)

println "Kotlin package: ${kotlinPackage}"

if (previous) {
    def added = constants.keySet().findAll {
        !previous.contains(it)
    }

    def removed = previous.findAll {
        !constants.containsKey(it)
    }.sort()

    println "Added ${added.size()}${added ? ': ' + added.join(', ') : ''}"

    println(
        "Removed ${removed.size()}" +
            "${removed ? ' (references to these will no longer compile): ' + removed.join(', ') : ''}"
    )
}

if (skipped) {
    println(
        "Skipped ${skipped.size()} names listed in codepoints.json " +
            "but missing from the font: ${skipped.join(', ')}"
    )
}
