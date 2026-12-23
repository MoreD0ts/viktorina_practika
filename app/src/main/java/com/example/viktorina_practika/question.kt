package com.example.viktorina_practika
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Question(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

fun loadQuestions(context: Context): List<Question> {
    val jsonString = context.assets.open("questions.json").bufferedReader().use { it.readText() }
    val type = object : TypeToken<List<Question>>() {}.type
    return Gson().fromJson(jsonString, type)
}
