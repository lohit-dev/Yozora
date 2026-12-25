package com.king_grey.yozora.data.repositories

import dalvik.system.DexClassLoader
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.util.Enumeration

/** Loads platform classes first, then extension classes, then Yozora's shared extension API. */
internal class AnimeExtensionClassLoader(
    dexPath: String,
    optimizedDirectory: String,
    librarySearchPath: String?,
    parent: ClassLoader,
) : DexClassLoader(dexPath, optimizedDirectory, librarySearchPath, parent) {
    private val platformClassLoader = ClassLoader.getSystemClassLoader()

    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        var loaded = findLoadedClass(name)
        if (loaded == null) {
            loaded = platformClassLoader?.loadOrNull(name)
                ?: findClassOrNull(name)
                ?: super.loadClass(name, resolve)
        }
        if (resolve) resolveClass(loaded)
        return loaded
    }

    override fun getResource(name: String?): URL? =
        platformClassLoader?.getResource(name) ?: findResource(name) ?: super.getResource(name)

    override fun getResources(name: String?): Enumeration<URL> {
        val platform = platformClassLoader?.getResources(name)
        val local = findResources(name)
        val parentResources = parent?.getResources(name)
        val resources = buildList {
            while (platform?.hasMoreElements() == true) add(platform.nextElement())
            while (local.hasMoreElements()) add(local.nextElement())
            while (parentResources?.hasMoreElements() == true) add(parentResources.nextElement())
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
