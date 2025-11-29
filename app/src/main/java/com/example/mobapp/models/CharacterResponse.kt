package com.example.mobapp.models

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class CharacterResponse(
    val results: List<Character>
)