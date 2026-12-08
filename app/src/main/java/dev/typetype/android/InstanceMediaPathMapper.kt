package dev.typetype.android

import coil3.map.Mapper
import coil3.request.Options

internal class InstanceMediaPathMapper(
    private val resolveMediaPath: (String) -> String?,
) : Mapper<String, String> {
    override fun map(data: String, options: Options): String? = resolveMediaPath(data)
}
