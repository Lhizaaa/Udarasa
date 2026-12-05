package com.udarasa.app.ui.symptom

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.domain.model.AsthmaControlLevel
import com.udarasa.app.domain.model.GinaQuestion
import com.udarasa.app.ui.components.QuestionCard
import com.udarasa.app.ui.theme.UdarasaTheme

@StringRes
fun GinaQuestion.shortTextRes(): Int = when (this) {
    GinaQuestion.DAYTIME_SYMPTOMS -> R.string.gina_daytime_symptoms
    GinaQuestion.NIGHT_WAKING -> R.string.gina_night_waking
    GinaQuestion.RELIEVER_NEED -> R.string.gina_reliever_need
    GinaQuestion.ACTIVITY_LIMITATION -> R.string.gina_activity_limitation
}

@StringRes
fun AsthmaControlLevel.labelRes(): Int = when (this) {
    AsthmaControlLevel.TERKONTROL -> R.string.control_controlled
    AsthmaControlLevel.TERKONTROL_SEBAGIAN -> R.string.control_partly
    AsthmaControlLevel.TIDAK_TERKONTROL -> R.string.control_uncontrolled
}

@Composable
fun SymptomCheckScreen(
    viewModel: SymptomCheckViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToResult: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.savedAssessmentId) {
        uiState.savedAssessmentId?.let(onNavigateToResult)
    }
    SymptomCheckContent(
        uiState = uiState,
        onAnswerChange = viewModel::onAnswerChange,
        onSubmit = viewModel::submit,
        onBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymptomCheckContent(
    uiState: SymptomCheckUiState,
    onAnswerChange: (GinaQuestion, Boolean) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.symptom_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(modifier = Modifier.widthIn(max = 640.dp).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
                    uiState.errorRes?.let { error ->
                        Text(
                            text = stringResource(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSubmit()
                        },
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.symptom_submit))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "intro") {
                    Text(
                        text = stringResource(R.string.symptom_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem(),
                    )
                }
                items(GinaQuestion.entries, key = { it.name }) { question ->
                    QuestionCard(
                        text = stringResource(question.shortTextRes()),
                        supportingText = stringResource(R.string.symptom_question_supporting),
                        checked = uiState.answers[question] == true,
                        onCheckedChange = { onAnswerChange(question, it) },
                        modifier = Modifier.fillMaxWidth().animateItem(),
                    )
                }
                item(key = "score") {
                    ScorePreview(
                        score = uiState.score,
                        controlLevel = uiState.controlLevel,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScorePreview(score: Int, controlLevel: AsthmaControlLevel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.symptom_score_preview, score, stringResource(controlLevel.labelRes())),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@PreviewLightDark
@Composable
private fun SymptomCheckContentPreview() {
    UdarasaTheme {
        Surface {
            SymptomCheckContent(
                uiState = SymptomCheckUiState(
                    answers = GinaQuestion.entries.associateWith { it == GinaQuestion.DAYTIME_SYMPTOMS },
                ),
                onAnswerChange = { _, _ -> },
                onSubmit = {},
            )
        }
    }
}
