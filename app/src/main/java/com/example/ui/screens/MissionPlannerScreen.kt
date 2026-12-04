package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel

@Composable
fun MissionPlannerScreen(viewModel: MikasaViewModel) {
    val state by viewModel.missionPlanState.collectAsState()
    var goal by remember { mutableStateOf("") }

    CosmicBackdrop(accentColor = ElectricCyan) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Goal-to-Action", "Turn a goal into a reviewable mission plan")
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("YOUR GOAL", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    OutlinedTextField(
                        value = goal,
                        onValueChange = { goal = it.take(500) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        placeholder = { Text("Example: Learn Android development in 30 days") }
                    )
                    Button(
                        onClick = { viewModel.generateMissionPlan(goal) },
                        enabled = goal.isNotBlank() && !state.isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.isGenerating) "Planning…" else "Generate safe mission plan") }
                    if (state.isGenerating) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator()
                        Text("Preparing steps. Nothing is being executed.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (state.error != null) {
                item {
                    GlassCard(accentColor = AmberSignal) {
                        Text("PLAN STATUS", color = AmberSignal, style = MaterialTheme.typography.labelSmall)
                        Text(state.error.orEmpty(), color = TextSecondary)
                    }
                }
            }
            if (state.steps.isNotEmpty()) {
                item {
                    GlassCard(accentColor = ElectricCyan) {
                        Text("MISSION PREVIEW", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                        Text(state.goal, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text("Review every step. No phone action, message, call, purchase or external change is performed here.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                itemsIndexed(state.steps) { index, step ->
                    GlassCard(accentColor = ElectricCyan) {
                        Text("STEP ${index + 1}", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                        Text(step, color = TextPrimary)
                    }
                }
                item {
                    GlassCard(accentColor = NeonEmerald) {
                        if (state.createdCount == 0) {
                            Button(
                                onClick = { viewModel.approveMissionPlan() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Approve & create ${state.steps.size} tasks") }
                        } else {
                            Text("TASKS CREATED", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                            Text("${state.createdCount} of ${state.steps.size} tasks were added to Tasks.", color = TextPrimary)
                        }
                        OutlinedButton(onClick = { viewModel.clearMissionPlan(); goal = "" }, modifier = Modifier.fillMaxWidth()) {
                            Text("Clear mission")
                        }
                    }
                }
            }
        }
    }
}
