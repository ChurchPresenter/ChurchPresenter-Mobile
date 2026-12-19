package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.TutorialCategory
import com.church.presenter.churchpresentermobile.network.LearnService
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "LearnViewModel"

/**
 * Settings → Tutorials & blog: the website's tutorial videos and blog posts, in [language].
 *
 * The two lists load together and fail separately, so a blog that cannot be read
 * still leaves the tutorials on screen.
 *
 * @param language The website's code for the language to list in (see `siteLanguage`).
 */
class LearnViewModel(
    private val language: String,
    private val service: LearnService = LearnService(),
) : ViewModel() {

    private val _tutorials = MutableStateFlow<List<TutorialCategory>>(emptyList())
    val tutorials: StateFlow<List<TutorialCategory>> = _tutorials.asStateFlow()

    private val _blog = MutableStateFlow(BlogIndex())
    val blog: StateFlow<BlogIndex> = _blog.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** True when a list could not be read — the page then offers Retry beside the website links. */
    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    init {
        load()
    }

    /** Reads both lists again. Ignored while a load is already running. */
    fun load() {
        if (_isLoading.value) return
        _isLoading.value = true
        _failed.value = false
        viewModelScope.launch {
            try {
                val tutorials = async { service.tutorials(language) }
                val posts = async { service.blog(language) }
                tutorials.await()
                    .onSuccess { _tutorials.value = it }
                    .onFailure { fail("tutorials", it) }
                posts.await()
                    .onSuccess { _blog.value = it }
                    .onFailure { fail("blog", it) }
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun fail(what: String, error: Throwable) {
        Logger.e(TAG, "load $what ($language) — FAILED: ${error.message}", error)
        _failed.value = true
    }
}
