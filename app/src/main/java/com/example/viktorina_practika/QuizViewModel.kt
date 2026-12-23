package com.example.viktorina_practika
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Attempt(
    val date: String,
    val score: Int,
    val total: Int
)

class QuizViewModel : ViewModel() {
    companion object {
        const val QUESTION_TIME_LIMIT = 20
    }

    var questions by mutableStateOf<List<Question>>(emptyList())
    var currentIndex by mutableIntStateOf(0)
    var questionTimeLeft by mutableIntStateOf(QUESTION_TIME_LIMIT)
    var score by mutableIntStateOf(0)

    val userAnswers = mutableStateMapOf<Int, Int>()
    val history = mutableStateListOf<Attempt>()

    var isFiftyFiftyUsed by mutableStateOf(false)
    var hiddenOptions by mutableStateOf<Set<Int>>(emptySet())

    private var questionTimerJob: Job? = null
    private var isQuizFinished = false

    fun startQuiz(context: Context, onReady: () -> Unit, onQuizFinished: () -> Unit) {
        val loaded = loadQuestions(context)
        questions = loaded.shuffled()
        currentIndex = 0
        score = 0
        userAnswers.clear()
        isFiftyFiftyUsed = false
        hiddenOptions = emptySet()
        isQuizFinished = false

        startQuestionTimer(context, onQuizFinished)
        onReady()
    }

    private fun startQuestionTimer(context: Context, onQuizFinished: () -> Unit) {
        questionTimerJob?.cancel()
        questionTimeLeft = QUESTION_TIME_LIMIT
        questionTimerJob = viewModelScope.launch {
            while (questionTimeLeft > 0) {
                delay(1000L)
                questionTimeLeft--
            }
            submitAnswer(context, -1, onQuizFinished)
        }
    }

    fun submitAnswer(context: Context, selectedIndex: Int, onQuizFinished: () -> Unit) {
        if (isQuizFinished) return
        questionTimerJob?.cancel()
        userAnswers[currentIndex] = selectedIndex

        if (selectedIndex == questions[currentIndex].correctAnswerIndex) {
            score++
        }

        if (currentIndex + 1 < questions.size) {
            currentIndex++
            hiddenOptions = emptySet()
            startQuestionTimer(context, onQuizFinished)
        } else {
            finishQuiz(context, onQuizFinished)
        }
    }

    private fun finishQuiz(context: Context, onQuizFinished: () -> Unit) {
        if (isQuizFinished) return
        isQuizFinished = true
        questionTimerJob?.cancel()
        saveAttempt(context)
        onQuizFinished()
    }

    fun useFiftyFifty() {
        if (isFiftyFiftyUsed || questions.isEmpty()) return
        val currentQ = questions[currentIndex]
        val wrongIndices = currentQ.options.indices.filter { it != currentQ.correctAnswerIndex }
        hiddenOptions = wrongIndices.shuffled().take(2).toSet()
        isFiftyFiftyUsed = true
    }

    private fun saveAttempt(context: Context) {
        val prefs = context.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE)
        val currentDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        val newAttempt = Attempt(currentDate, score, questions.size)

        loadHistory(context)
        history.add(0, newAttempt)

        val json = Gson().toJson(history.toList())
        prefs.edit().putString("history_list", json).apply()
    }

    fun loadHistory(context: Context) {
        val prefs = context.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("history_list", null) ?: return
        val type = object : TypeToken<List<Attempt>>() {}.type
        val savedList: List<Attempt> = Gson().fromJson(json, type)
        history.clear()
        history.addAll(savedList)
    }

    override fun onCleared() {
        super.onCleared()
        questionTimerJob?.cancel()
    }
}
