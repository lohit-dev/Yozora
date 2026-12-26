package com.king_grey.yozora.data.repositories

import dalvik.system.DexClassLoader
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.util.Enumeration

/** Loads parent classes first, then extension classes. */
internal class AnimeExtensionClassLoader(
    dexPath: String,
    optimizedDirectory: String,
    librarySearchPath: String?,
    parent: ClassLoader,
) : DexClassLoader(dexPath, optimizedDirectory, librarySearchPath, parent) {

    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        var loaded = findLoadedClass(name)
        if (loaded == null) {
            loaded = parent?.loadOrNull(name)
                ?: findClassOrNull(name)
                ?: super.loadClass(name, resolve)
        }
        if (resolve) resolveClass(loaded)
        return loaded
    }

    override fun getResource(name: String?): URL? =
        parent?.getResource(name) ?: findResource(name) ?: super.getResource(name)

    override fun getResources(name: String?): Enumeration<URL> {
        val parentResources = parent?.getResources(name)
        val local = findResources(name)
        val resources = buildList {
            while (parentResources?.hasMoreElements() == true) add(parentResources.nextElement())
            while (local.hasMoreElements()) add(local.nextElement())
        }
        val iterator = resources.iterator()
        return object : Enumeration<URL> {
            override fun hasMoreElements(): Boolean = iterator.hasNext()
            override fun nextElement(): URL = iterator.next()
        }
    }

    override fun getResourceAsStream(name: String?): InputStream? = try {
        getResource(name)?.openStream()
    } catch (_: IOException) {
        null
    }

    private fun ClassLoader.loadOrNull(name: String): Class<*>? =
        runCatching { loadClass(name) }.getOrNull()

    private fun findClassOrNull(name: String): Class<*>? =
        runCatching { findClass(name) }.getOrNull()
}
