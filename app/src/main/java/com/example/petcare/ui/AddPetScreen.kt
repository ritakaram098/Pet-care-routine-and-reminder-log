package com.example.petcare.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.petcare.data.Pet
import com.example.petcare.network.BreedDto
import com.example.petcare.utils.ImageUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPetScreen(
    viewModel: PetViewModel,
    petId: Long = 0L,
    onNavigateBack: () -> Unit
) {
    val isEditMode = petId > 0L
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Dog") }
    var breed by remember { mutableStateOf("Golden Retriever") }
    var sex by remember { mutableStateOf("Male") }
    var birthDate by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }

    // Stored Breed Info from API
    var breedTemperament by remember { mutableStateOf("") }
    var breedLifespan by remember { mutableStateOf("") }
    var breedWeightRange by remember { mutableStateOf("") }
    var breedImageUrl by remember { mutableStateOf("") }

    var isManualBreed by remember { mutableStateOf(false) }
    var breedSearchQuery by remember { mutableStateOf("") }
    var breedDropdownExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoadingPet by remember { mutableStateOf(isEditMode) }

    val breedUiState by viewModel.breedUiState.collectAsState()

    // Pre-populate if in edit mode
    LaunchedEffect(petId) {
        if (petId > 0L) {
            val existingPet = viewModel.getPetById(petId)
            if (existingPet != null) {
                name = existingPet.name
                type = existingPet.type
                breed = existingPet.breed
                sex = existingPet.sex
                birthDate = existingPet.birthDate
                weight = existingPet.weight
                notes = existingPet.notes
                photoUri = existingPet.photoUri
                breedTemperament = existingPet.breedTemperament
                breedLifespan = existingPet.breedLifespan
                breedWeightRange = existingPet.breedWeightRange
                breedImageUrl = existingPet.breedImageUrl
            }
            isLoadingPet = false
        }
    }

    // Trigger API breed lookup when pet type changes
    LaunchedEffect(type) {
        if (type.equals("Dog", ignoreCase = true) || type.equals("Cat", ignoreCase = true)) {
            viewModel.loadBreeds(type)
        }
    }

    // Photo Picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val privatePath = ImageUtils.copyImageToAppPrivateStorage(context, uri)
            if (privatePath != null) {
                photoUri = privatePath
            } else {
                photoUri = uri.toString()
            }
        }
    }

    val petTypes = listOf("Dog", "Cat", "Bird", "Rabbit", "Fish", "Reptile")
    val sexOptions = listOf("Male", "Female")
    var sexExpanded by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            birthDate = formatter.format(Date(millis))
                        }
                    }
                ) {
                    Text("OK", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.secondary)
                }
            },
            shape = RoundedCornerShape(20.dp)
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEditMode) "Edit Pet Profile" else "Add a New Pet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEditMode) "Update companion details" else "Create a profile for your companion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isLoadingPet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Photo Selection Header
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUri.isNotBlank()) {
                                val imgModel = if (photoUri.startsWith("/")) File(photoUri) else photoUri
                                AsyncImage(
                                    model = imgModel,
                                    contentDescription = "Pet Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = "Add Photo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Choose Photo", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoUri.isBlank()) "Select Profile Photo" else "Change Photo", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Pet Name Field
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Pet Name *") },
                    placeholder = { Text("e.g. Max, Luna, Milo") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.secondary,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Pet Type Selection Grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pet Animal Type *",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    petTypes.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { option ->
                                Box(modifier = Modifier.weight(1f)) {
                                    PetTypeCard(
                                        title = option,
                                        icon = Icons.Default.Pets,
                                        isSelected = (type.equals(option, ignoreCase = true)),
                                        onClick = {
                                            if (!type.equals(option, ignoreCase = true)) {
                                                type = option
                                                // Clear stale breed details on type change
                                                breed = ""
                                                breedTemperament = ""
                                                breedLifespan = ""
                                                breedWeightRange = ""
                                                breedImageUrl = ""
                                                isManualBreed = false
                                            }
                                        }
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Breed Selection Field (API or Manual)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Breed *",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (type.equals("Dog", ignoreCase = true) || type.equals("Cat", ignoreCase = true)) {
                            TextButton(onClick = {
                                isManualBreed = !isManualBreed
                                if (isManualBreed) {
                                    breedTemperament = ""
                                    breedLifespan = ""
                                    breedWeightRange = ""
                                    breedImageUrl = ""
                                }
                            }) {
                                Text(
                                    text = if (isManualBreed) "Switch to API Breed List" else "Enter Custom Breed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if ((type.equals("Dog", ignoreCase = true) || type.equals("Cat", ignoreCase = true)) && !isManualBreed) {
                        // API Breed Search & Selection Dropdown
                        when (val state = breedUiState) {
                            is BreedUiState.Loading -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
                                        Text("Fetching ${type} breed catalog...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            is BreedUiState.Error -> {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = {
                                                if (type.equals("Dog", ignoreCase = true)) viewModel.fetchDogBreeds()
                                                else viewModel.fetchCatBreeds()
                                            }) {
                                                Icon(Icons.Default.Refresh, contentDescription = "Retry", modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Retry API")
                                            }
                                            TextButton(onClick = { isManualBreed = true }) {
                                                Text("Enter Manually")
                                            }
                                        }
                                    }
                                }
                            }
                            is BreedUiState.Success -> {
                                ExposedDropdownMenuBox(
                                    expanded = breedDropdownExpanded,
                                    onExpandedChange = { breedDropdownExpanded = it },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = if (breedSearchQuery.isNotBlank() && breedDropdownExpanded) breedSearchQuery else breed,
                                        onValueChange = { query ->
                                            breedSearchQuery = query
                                            viewModel.filterBreeds(query)
                                            breedDropdownExpanded = true
                                        },
                                        label = { Text("Search / Select Breed") },
                                        placeholder = { Text("Type to filter breed list...") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = breedDropdownExpanded) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = breedDropdownExpanded,
                                        onDismissRequest = { breedDropdownExpanded = false },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        if (state.filteredBreeds.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("No breeds found. Tap to use custom.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) },
                                                onClick = {
                                                    if (breedSearchQuery.isNotBlank()) {
                                                        breed = breedSearchQuery
                                                    }
                                                    breedDropdownExpanded = false
                                                }
                                            )
                                        } else {
                                            state.filteredBreeds.forEach { breedDto ->
                                                val breedName = breedDto.name ?: "Unknown"
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text(breedName, fontWeight = FontWeight.Bold)
                                                            if (!breedDto.temperament.isNullOrBlank()) {
                                                                Text(breedDto.temperament, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1)
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        breed = breedName
                                                        breedTemperament = breedDto.temperament ?: ""
                                                        breedLifespan = breedDto.lifeSpan ?: ""
                                                        breedWeightRange = breedDto.weight?.metric ?: ""
                                                        breedImageUrl = breedDto.image?.url ?: ""
                                                        breedSearchQuery = ""
                                                        breedDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {}
                        }
                    } else {
                        // Manual Breed Field
                        OutlinedTextField(
                            value = breed,
                            onValueChange = {
                                breed = it
                                breedTemperament = ""
                                breedLifespan = ""
                                breedWeightRange = ""
                                breedImageUrl = ""
                            },
                            label = { Text("Breed Name *") },
                            placeholder = { Text("e.g. Mixed, Persian, Budgie, Netherland Dwarf") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }

                // Selected API Breed Preview Banner (if selected from API)
                if (breedTemperament.isNotBlank() || breedLifespan.isNotBlank() || breedWeightRange.isNotBlank() || breedImageUrl.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (breedImageUrl.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = breedImageUrl,
                                        contentDescription = breed,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Selected Breed Info ($breed)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                if (breedTemperament.isNotBlank()) {
                                    Text("Temperament: $breedTemperament", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                if (breedLifespan.isNotBlank()) {
                                    Text("Lifespan: $breedLifespan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }

                // Date of Birth Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("Date of Birth *") },
                        placeholder = { Text("Select date") },
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = "Select Date", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.secondary,
                            disabledLabelColor = MaterialTheme.colorScheme.secondary,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Gender / Sex Selector
                ExposedDropdownMenuBox(
                    expanded = sexExpanded,
                    onExpandedChange = { sexExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = sex,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Gender / Sex *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sexExpanded) },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = sexExpanded,
                        onDismissRequest = { sexExpanded = false },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        sexOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    sex = option
                                    sexExpanded = false
                                }
                            )
                        }
                    }
                }

                // Initial Weight Field (Legacy/Initial)
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Initial Weight (e.g. 12.5 kg)") },
                    placeholder = { Text("Optional initial weight") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Optional Notes Field
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Optional Notes / Medical Info") },
                    placeholder = { Text("Microchip number, allergies, special diet...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Save Button
                Button(
                    onClick = {
                        if (name.isBlank() || type.isBlank() || breed.isBlank() || birthDate.isBlank()) {
                            errorMessage = "Please fill in all required fields (Name, Animal Type, Breed, Date of Birth)."
                        } else {
                            viewModel.savePet(
                                id = petId,
                                name = name,
                                type = type,
                                breed = breed,
                                sex = sex,
                                birthDate = birthDate,
                                weight = weight,
                                notes = notes,
                                photoUri = photoUri,
                                breedTemperament = breedTemperament,
                                breedLifespan = breedLifespan,
                                breedWeightRange = breedWeightRange,
                                breedImageUrl = breedImageUrl,
                                onSuccess = {
                                    onNavigateBack()
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = if (isEditMode) "Update Pet Profile" else "Save Pet Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PetTypeCard(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val drawableResId = remember(title) { getPetDrawableId(context, title) }

    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .height(86.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                if (drawableResId != 0) {
                    Image(
                        painter = painterResource(id = drawableResId),
                        contentDescription = title,
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

fun getPetDrawableId(context: Context, type: String): Int {
    val resName = when (type.lowercase().trim()) {
        "dog" -> "card_dog"
        "cat" -> "card_cat"
        "bird" -> "card_bird"
        "rabbit" -> "card_rabbit"
        "fish" -> "card_fish"
        "reptile" -> "card_reptile"
        else -> "card_other"
    }
    return context.resources.getIdentifier(resName, "drawable", context.packageName)
}

