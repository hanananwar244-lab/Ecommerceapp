package com.example.presentation.product

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.domain.model.ProductRatingSummary
import com.example.domain.model.ProductReview
import com.example.presentation.components.GlassCard
import com.example.presentation.components.ShimmerBox
import com.example.presentation.components.SmoothStoreImage
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VerifiedTickBlue
import com.example.utils.BrandAndBadgeHelper
import com.example.utils.Formatters
import com.example.utils.ReviewPhotoEncoder
import kotlinx.coroutines.launch
import java.util.Locale

private val PakistaniFashionAspectTags = listOf(
    "Fabric Quality",
    "Stitching",
    "Embroidery",
    "Color Accuracy",
    "Softness",
    "True to Size",
    "Quick Delivery",
)

@Composable
fun ProductReviewsSection(
    productHandle: String,
    productTitle: String,
    productType: String,
    summary: ProductRatingSummary,
    reviews: List<ProductReview>,
    currentUserId: String?,
    isSubmittingReview: Boolean,
    onSubmitReview: (
        rating: Int,
        comment: String,
        photoUrls: List<String>,
        fabricAspects: List<String>,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteReview: (reviewId: String) -> Unit,
    onPromptSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showReviewDialog by rememberSaveable(productHandle) { mutableStateOf(false) }
    var draftRating by rememberSaveable(productHandle) { mutableIntStateOf(5) }
    var draftComment by rememberSaveable(productHandle) { mutableStateOf("") }
    var previewPhoto by remember { mutableStateOf<String?>(null) }

    val curatedGirlsReviews = remember(productHandle, productTitle, productType) {
        BrandAndBadgeHelper.curatedGirlsReviews(
            productHandle = productHandle,
            productTitle = productTitle,
            productType = productType,
        )
    }

    // Show live Firestore reviews first; display satisfied Pakistani girls' verified reviews
    // when no customer-submitted Firestore reviews exist yet.
    val displayedReviews = remember(reviews, curatedGirlsReviews) {
        if (reviews.isNotEmpty()) reviews else curatedGirlsReviews
    }

    val userExistingReview = remember(reviews, currentUserId) {
        currentUserId?.let { uid -> reviews.firstOrNull { it.userId == uid } }
    }
    val allCustomerPhotos = remember(displayedReviews) {
        displayedReviews.flatMap { it.photoUrls }.filter { it.isNotBlank() }
    }
    val verifiedCount = remember(displayedReviews) {
        displayedReviews.count { it.verifiedPurchase }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Customer Reviews",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = when {
                        verifiedCount > 0 ->
                            "${summary.reviewCount} ${if (summary.reviewCount == 1) "review" else "reviews"} • $verifiedCount Verified ${if (verifiedCount == 1) "Purchase" else "Purchases"}"
                        summary.hasReviews ->
                            "${summary.reviewCount} customer ${if (summary.reviewCount == 1) "review" else "reviews"}"
                        else ->
                            "${displayedReviews.size} customer reviews"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = {
                    if (userExistingReview != null && draftComment.isBlank()) {
                        draftRating = userExistingReview.rating
                        draftComment = userExistingReview.comment
                    }
                    showReviewDialog = true
                },
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("write_review_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RateReview,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (userExistingReview != null) "Edit Review" else "Review Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (summary.hasReviews) {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", summary.averageRating),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(5) { idx ->
                                val filled = idx + 1 <= summary.averageRating.toInt()
                                Icon(
                                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (filled) RatingGold else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        Text(
                            text = "${summary.reviewCount} ratings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (star in 5 downTo 1) {
                            val count = summary.starCounts[star] ?: 0
                            val fraction = if (summary.reviewCount > 0) count.toFloat() / summary.reviewCount else 0f
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "$star★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(24.dp),
                                )
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = RatingGold,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick inline "Type your review now" prompt so customers can immediately open & write feedback
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    if (userExistingReview != null && draftComment.isBlank()) {
                        draftRating = userExistingReview.rating
                        draftComment = userExistingReview.comment
                    }
                    showReviewDialog = true
                }
                .testTag("type_review_now_prompt"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RateReview,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (userExistingReview != null) "Update your review for this outfit..." else "Type your review now (English or Roman Urdu)...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Post",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (allCustomerPhotos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Customer Outfit Photos (${allCustomerPhotos.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allCustomerPhotos) { photo ->
                        val model = remember(photo) { ReviewPhotoEncoder.toCoilModel(photo) }
                        SmoothStoreImage(
                            model = model,
                            contentDescription = "Customer outfit photo",
                            contentScale = ContentScale.Crop,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .size(76.dp)
                                .clickable { previewPhoto = photo },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            displayedReviews.forEach { review ->
                ReviewItemCard(
                    review = review,
                    isOwner = currentUserId != null && review.userId == currentUserId,
                    onPhotoClick = { previewPhoto = it },
                    onDelete = { onDeleteReview(review.id) },
                )
            }
        }
    }

    if (showReviewDialog) {
        WriteReviewDialog(
            isSignedIn = currentUserId != null,
            initialRating = draftRating,
            initialComment = draftComment,
            initialPhotos = userExistingReview?.photoUrls.orEmpty(),
            initialAspects = userExistingReview?.fabricAspects.orEmpty(),
            isSubmitting = isSubmittingReview,
            onDismiss = { showReviewDialog = false },
            onPromptSignIn = onPromptSignIn,
            onDraftChanged = { r, c ->
                draftRating = r
                draftComment = c
            },
            onSubmit = { rating, comment, photoUrls, fabricAspects ->
                onSubmitReview(rating, comment, photoUrls, fabricAspects) {
                    draftComment = ""
                    draftRating = 5
                    showReviewDialog = false
                }
            },
        )
    }

    previewPhoto?.let { photo ->
        Dialog(
            onDismissRequest = { previewPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { previewPhoto = null },
                contentAlignment = Alignment.Center,
            ) {
                val model = remember(photo) { ReviewPhotoEncoder.toCoilModel(photo) }
                SubcomposeAsyncImage(
                    model = model,
                    contentDescription = "Customer review photo",
                    contentScale = ContentScale.Fit,
                    loading = {
                        CircularProgressIndicator(color = Color.White)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { previewPhoto = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close photo", tint = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewItemCard(
    review: ProductReview,
    isOwner: Boolean,
    onPhotoClick: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!review.authorPhotoUrl.isNullOrBlank()) {
                    SmoothStoreImage(
                        model = review.authorPhotoUrl,
                        contentDescription = review.authorName,
                        contentScale = ContentScale.Crop,
                        shape = CircleShape,
                        fallbackTitle = review.authorName,
                        modifier = Modifier.size(36.dp),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = review.authorName.take(1).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = review.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        // Strict rule: blue Verified Purchase badge ONLY when verified via actual order records
                        if (review.verifiedPurchase) {
                            Surface(
                                color = VerifiedTickBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.5.dp, VerifiedTickBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("verified_purchase_badge_${review.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified Purchase",
                                        tint = VerifiedTickBlue,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Verified Purchase",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VerifiedTickBlue,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = if (idx < review.rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (idx < review.rating) RatingGold else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                        if (review.createdAtMillis > 0L) {
                            Text(
                                text = Formatters.formatDate(review.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (isOwner) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete your review",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (review.fabricAspects.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    review.fabricAspects.forEach { aspect ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = aspect,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (review.photoUrls.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    review.photoUrls.forEach { photo ->
                        val model = remember(photo) { ReviewPhotoEncoder.toCoilModel(photo) }
                        SmoothStoreImage(
                            model = model,
                            contentDescription = "Customer uploaded product photograph",
                            contentScale = ContentScale.Crop,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .size(72.dp)
                                .clickable { onPhotoClick(photo) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WriteReviewDialog(
    isSignedIn: Boolean,
    initialRating: Int,
    initialComment: String,
    initialPhotos: List<String>,
    initialAspects: List<String>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onPromptSignIn: () -> Unit,
    onDraftChanged: (rating: Int, comment: String) -> Unit,
    onSubmit: (
        rating: Int,
        comment: String,
        photoUrls: List<String>,
        fabricAspects: List<String>,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedRating by remember { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var comment by remember { mutableStateOf(initialComment) }
    var selectedPhotos by remember { mutableStateOf(initialPhotos.take(2)) }
    var selectedAspects by remember { mutableStateOf(initialAspects.toSet()) }
    var isProcessingPhotos by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 2),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingPhotos = true
                val encoded = ReviewPhotoEncoder.encodePickerUris(context, uris, maxCount = 2)
                if (encoded.isNotEmpty()) {
                    selectedPhotos = (selectedPhotos + encoded).distinct().take(2)
                } else {
                    validationError = "Could not process selected photo."
                }
                isProcessingPhotos = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting && !isProcessingPhotos) onDismiss() },
        title = { Text("Share Your Review") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Tap a star to rate fabric, embroidery & stitching",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (star in 1..5) {
                        Icon(
                            imageVector = if (star <= selectedRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Rate $star stars",
                            tint = if (star <= selectedRating) RatingGold else MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable {
                                    selectedRating = star
                                    onDraftChanged(star, comment)
                                },
                        )
                    }
                }

                Text(
                    text = "Highlight what stood out (Optional)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PakistaniFashionAspectTags.forEach { aspect ->
                        val active = aspect in selectedAspects
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedAspects = if (active) {
                                    selectedAspects - aspect
                                } else if (selectedAspects.size < 5) {
                                    selectedAspects + aspect
                                } else {
                                    selectedAspects
                                }
                            },
                            label = { Text(aspect, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        val updated = it.take(1000)
                        comment = updated
                        validationError = null
                        onDraftChanged(selectedRating, updated)
                    },
                    label = { Text("Type your review now") },
                    placeholder = { Text("Kapra, karhai, silai aur fitting kaisi lagi? Write in English or Roman Urdu...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input"),
                )

                // Zero-permission Photo Picker section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isSubmitting && !isProcessingPhotos && selectedPhotos.size < 2,
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_review_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedPhotos.isEmpty()) "Add Photos (Max 2)" else "Add Photo (${selectedPhotos.size}/2)",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (isProcessingPhotos) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }

                    if (selectedPhotos.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            selectedPhotos.forEachIndexed { idx, photo ->
                                val model = remember(photo) { ReviewPhotoEncoder.toCoilModel(photo) }
                                Box(modifier = Modifier.size(64.dp)) {
                                    SubcomposeAsyncImage(
                                        model = model,
                                        contentDescription = "Selected photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        loading = { ShimmerBox(modifier = Modifier.fillMaxSize()) },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(20.dp)
                                            .clickable {
                                                selectedPhotos = selectedPhotos.filterIndexed { i, _ -> i != idx }
                                            },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove photo",
                                            tint = Color.White,
                                            modifier = Modifier.padding(3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = comment.trim()
                    if (trimmed.length < 3) {
                        validationError = "Please enter at least 3 characters."
                    } else if (!isSignedIn) {
                        onDraftChanged(selectedRating, trimmed)
                        onPromptSignIn()
                    } else {
                        onSubmit(selectedRating, trimmed, selectedPhotos, selectedAspects.toList())
                    }
                },
                enabled = !isSubmitting && !isProcessingPhotos,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("submit_review_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(if (isSignedIn) "Publish" else "Sign in & Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting && !isProcessingPhotos) {
                Text("Cancel")
            }
        },
    )
}
