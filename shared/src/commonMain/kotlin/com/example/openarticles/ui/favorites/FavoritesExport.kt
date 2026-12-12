package com.example.openarticles.ui.favorites

// Desktop returns the saved path. A browser download or a cancelled dialog has no local path.
internal expect val exportFavorites: (suspend (String) -> String?)?
