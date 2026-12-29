package com.darkglassd3v.tabreader.logic

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** La libreria caricata, con la cartella dove stanno i suoi file. */
class LoadedLibrary(val library: Library, private val root: File) {
    fun file(part: Part): File = File(root, part.file)
}

/**
 * Libreria salvata nella memoria dell'app, in [baseDir]/library. Un import si scrive prima in
 * una cartella a parte e sostituisce la libreria solo se è completa: uno zip sbagliato non
 * cancella quella che c'era.
 */
class LibraryStore(private val baseDir: File) {
    private val current = File(baseDir, "library")
    private val previous = File(baseDir, "library-old")

    fun load(): LoadedLibrary? {
        val json = File(current, LibraryJson.FILE_NAME)
        // app chiusa a metà di un import, fra le due rinomine: si torna alla libreria di prima
        if (!json.isFile && File(previous, LibraryJson.FILE_NAME).isFile) {
            current.deleteRecursively()
            previous.renameTo(current)
        }
        if (!json.isFile) return null
        return LoadedLibrary(LibraryJson.parse(json.readText()), current)
    }

    fun import(zip: InputStream): LoadedLibrary {
        val staging = File(baseDir, "library-import").apply { deleteRecursively(); mkdirs() }
        try {
            unzip(zip, staging)
            val root = findRoot(staging)
            val library = LibraryJson.parse(File(root, LibraryJson.FILE_NAME).readText())
            library.songs.flatMap { it.parts }.forEach { part ->
                if (!File(root, part.file).isFile) throw LibraryException("Nello zip manca ${part.file}")
            }
            previous.deleteRecursively()
            if (current.exists() && !current.renameTo(previous)) throw LibraryException("Non riesco a sostituire la libreria")
            if (!root.renameTo(current)) {
                previous.renameTo(current)
                throw LibraryException("Non riesco a salvare la libreria nuova")
            }
            previous.deleteRecursively()
            return LoadedLibrary(library, current)
        } catch (e: IOException) {
            throw LibraryException("Lo zip non è leggibile: ${e.message}", e)
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun unzip(input: InputStream, target: File) {
        val targetPath = target.canonicalFile.toPath()
        var entries = 0
        var bytes = 0L
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = try { zip.nextEntry } catch (e: ZipException) { throw LibraryException("Il file non è uno zip valido", e) }
                    ?: break
                if (++entries > MAX_ENTRIES) throw LibraryException("Lo zip ha troppi file")
                // gli zip fatti con alcuni strumenti di Windows usano la barra rovesciata come separatore
                val name = entry.name.replace('\\', '/')
                if (!LibraryJson.isSafeRelativePath(name.trimEnd('/'))) {
                    throw LibraryException("Lo zip contiene un percorso non valido: ${entry.name}")
                }
                val out = File(target, name).canonicalFile
                if (!out.toPath().startsWith(targetPath)) throw LibraryException("Percorso non valido: ${entry.name}")
                if (entry.isDirectory || name.endsWith("/")) { out.mkdirs(); continue }
                out.parentFile?.mkdirs()
                out.outputStream().use { o ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = zip.read(buffer)
                        if (n < 0) break
                        bytes += n
                        if (bytes > MAX_BYTES) throw LibraryException("Lo zip è troppo grande")
                        o.write(buffer, 0, n)
                    }
                }
            }
        }
        if (entries == 0) throw LibraryException("Il file non è uno zip valido o è vuoto")
    }

    /** library.json in cima allo zip o dentro l'unica cartella che contiene (zip di una cartella). */
    private fun findRoot(staging: File): File {
        if (File(staging, LibraryJson.FILE_NAME).isFile) return staging
        val dirs = staging.listFiles()?.filter { it.isDirectory }.orEmpty()
        dirs.singleOrNull()?.takeIf { File(it, LibraryJson.FILE_NAME).isFile }?.let { return it }
        throw LibraryException("Nello zip manca ${LibraryJson.FILE_NAME}")
    }

    private companion object {
        const val MAX_ENTRIES = 5_000
        const val MAX_BYTES = 500L * 1024 * 1024
    }
}
