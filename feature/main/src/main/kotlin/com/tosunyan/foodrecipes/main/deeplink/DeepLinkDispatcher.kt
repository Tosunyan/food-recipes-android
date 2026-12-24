package com.tosunyan.foodrecipes.main.deeplink

import cafe.adriel.voyager.navigator.Navigator

private fun <T : Any> DeepLinkHandler<T>.parseAndOpen(
    link: DeepLink,
    navigator: Navigator,
): DeepLinkResult {
    val data = parse(link) ?: return DeepLinkResult.Invalid

    open(data, navigator)

    return DeepLinkResult.Handled
}

/** Routes each deep link to the first of [handlers] that owns it. */
internal class DeepLinkDispatcher(
    private val handlers: List<DeepLinkHandler<*>>,
) {

    fun dispatch(link: DeepLink, navigator: Navigator): DeepLinkResult {
        val handler = handlers.firstOrNull { it.owns(link) } ?: return DeepLinkResult.Unsupported

        return handler.parseAndOpen(link, navigator)
    }
}

internal enum class DeepLinkResult {
    Handled,
    Invalid,
    Unsupported,
}
