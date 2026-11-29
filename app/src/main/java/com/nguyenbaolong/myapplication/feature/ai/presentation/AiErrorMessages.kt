package com.nguyenbaolong.myapplication.feature.ai.presentation

import com.nguyenbaolong.myapplication.core.i18n.AppStrings
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind

fun localizedAiError(
    kind: AiErrorKind,
    retryAfterSeconds: Int?,
    strings: AppStrings
): String = when (kind) {
    AiErrorKind.DISABLED -> strings.aiErrDisabled
    AiErrorKind.INVALID_URL -> strings.aiErrInvalidUrl
    AiErrorKind.UNAUTHORIZED -> strings.aiErrUnauthorized
    AiErrorKind.PERSONA_NOT_FOUND -> strings.aiErrPersonaNotFound
    AiErrorKind.RATE_LIMITED -> strings.aiErrRateLimitedFormat(retryAfterSeconds)
    AiErrorKind.SERVER_BUSY -> strings.aiErrServerBusyFormat(retryAfterSeconds)
    AiErrorKind.GENERATION_FAILED -> strings.aiErrGenerationFailed
    AiErrorKind.TIMEOUT -> strings.aiErrTimeout
    AiErrorKind.NETWORK_ERROR, AiErrorKind.EMPTY_MESSAGE -> strings.aiErrNetwork
}
