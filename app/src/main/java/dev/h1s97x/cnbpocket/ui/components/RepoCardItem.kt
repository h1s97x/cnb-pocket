package dev.h1s97x.cnbpocket.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.h1s97x.cnbpocket.data.model.NullTime
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.ui.theme.CnbMono
import dev.h1s97x.cnbpocket.ui.theme.LocalCnbSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepoCardItem(
    repo: RepoCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    updatedAt: NullTime? = repo.lastUpdatedAt,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rank?.let {
                    Text(
                        "#$it",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    repo.nameSegment,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (repo.isPrivate) Meta("私有", color = LocalCnbSemanticColors.current.warning)
            }
            Text(
                "@${repo.ownerSegment}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            repo.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Meta("★ ${repo.starCount}")
                repo.increaseStar?.takeIf { it > 0 }?.let {
                    Meta(
                        "+$it",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Meta("Issue ${repo.openIssueCount}")
                Meta("PR ${repo.openPullRequestCount}")
                repo.language?.takeIf { it.isNotBlank() }?.let { Meta(it) }
                Meta(updatedAt?.displayText() ?: repo.updatedAt?.take(10) ?: "—")
            }
        }
    }
}

@Composable
private fun Meta(
    text: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
    )
}
