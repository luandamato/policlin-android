package br.com.policlinsaude.ui.activities.guidAuthorizer

import br.com.policlinsaude.util.helpers.UiState

/**
 * Ponte feature-specific entre o estado padrão do projeto ([UiState]) e o acesso
 * usado pelas telas da feature (preserva a semântica do legado
 * `ViewModelResponse.getData()` / `getResponseStatus()`).
 * Não é infraestrutura compartilhada.
 */
internal fun <T> UiState<T>?.getData(): T? =
    (this as? UiState.Success<T>)?.data

internal val <T> UiState<T>?.isLoading: Boolean
    get() = this is UiState.Loading
