package io.github.me7aben.knack.ui.kit

/** Text measuring shared by the scenes. */
internal object SceneText {
    /**
     * How many measured labels a scene keeps. A scene draws more than the default eight distinct
     * labels per frame (the plug's eight numbers plus its print), and past the cache size every
     * frame of a drag measured every label again.
     */
    const val CACHE = 32
}
