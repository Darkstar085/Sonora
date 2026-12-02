package com.beatofthedrum.alacdecoder

import androidx.media3.decoder.DecoderException

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class SonoraAlacDecoderException : DecoderException {
    constructor(message: String) : super(message)
    constructor(cause: Throwable) : super(cause)
}
