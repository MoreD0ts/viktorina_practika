package com.example.viktorina_practika
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    QuizAppNavigation()
                }
            }
        }
    }
}

@Composable
fun QuizAppNavigation(viewModel: QuizViewModel = viewModel()) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val navigateToResult = {
        navController.navigate("result") {
            popUpTo("menu")
        }
    }

    NavHost(
        navController = navController,
        startDestination = "menu",
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable("menu") {
            MenuScreen(
                onStartClick = {
                    viewModel.startQuiz(
                        context = context,
                        onReady = { navController.navigate("quiz") },
                        onQuizFinished = navigateToResult
                    )
                },
                onHistoryClick = {
                    viewModel.loadHistory(context)
                    navController.navigate("history")
                }
            )
        }

        composable("quiz") {
            QuizScreen(
                viewModel = viewModel,
                onQuizFinished = navigateToResult
            )
        }

        composable("result") {
            ResultScreen(
                viewModel = viewModel,
                onBackToMenu = { navController.popBackStack("menu", inclusive = false) }
            )
        }

        composable("history") {
            HistoryScreen(
                history = viewModel.history,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MenuScreen(onStartClick: () -> Unit, onHistoryClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Викторина", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onStartClick, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Начать викторину", fontSize = 18.sp)
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onHistoryClick, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("История попыток", fontSize = 18.sp)
        }
    }
}

@Composable
fun QuizScreen(viewModel: QuizViewModel, onQuizFinished: () -> Unit) {
    val context = LocalContext.current
    val questions = viewModel.questions
    if (questions.isEmpty()) return

    val currentQuestion = questions[viewModel.currentIndex]

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Вопрос ${viewModel.currentIndex + 1} из ${questions.size}",
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
            Text(
                text = "Время: ${viewModel.questionTimeLeft} с",
                color = if (viewModel.questionTimeLeft <= 5) Color.Red else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { viewModel.questionTimeLeft / QuizViewModel.QUESTION_TIME_LIMIT.toFloat() },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (viewModel.questionTimeLeft <= 5) Color.Red else MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = currentQuestion.question,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        currentQuestion.options.forEachIndexed { index, optionText ->
            val isHidden = viewModel.hiddenOptions.contains(index)
            Button(
                onClick = { viewModel.submitAnswer(context, index, onQuizFinished) },
                enabled = !isHidden,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Text(text = if (isHidden) "---" else optionText, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = { viewModel.useFiftyFifty() },
            enabled = !viewModel.isFiftyFiftyUsed,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (viewModel.isFiftyFiftyUsed) "Подсказка 50/50 использована" else "Подсказка 50/50")
        }
    }
}

@Composable
fun ResultScreen(viewModel: QuizViewModel, onBackToMenu: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Результат: ${viewModel.score} из ${viewModel.questions.size}",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("Разбор вопросов:", fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(viewModel.questions) { index, question ->
                val userAnswerIndex = viewModel.userAnswers[index] ?: -1
                val isCorrect = userAnswerIndex == question.correctAnswerIndex
                val userAnswerText = if (userAnswerIndex == -1) "Время вышло" else question.options[userAnswerIndex]
                val correctAnswerText = question.options[question.correctAnswerIndex]

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCorrect) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${index + 1}. ${question.question}", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Ваш ответ: $userAnswerText", color = if (isCorrect) Color(0xFF2E7D32) else Color.Red)
                        if (!isCorrect) {
                            Text("Правильный ответ: $correctAnswerText", color = Color(0xFF2E7D32))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Пояснение: ${question.explanation}", fontSize = 13.sp, color = Color.DarkGray)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onBackToMenu, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("В главное меню")
        }
    }
}

@Composable
fun HistoryScreen(history: List<Attempt>, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("История попыток", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Пока нет пройденных попыток", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(history) { attempt ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(attempt.date, fontSize = 16.sp)
                            Text(
                                text = "${attempt.score} / ${attempt.total}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

