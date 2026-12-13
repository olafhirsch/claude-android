// Snippet for the Settings Fragment. Imports to add:
//   import android.content.Intent
//   import android.widget.Toast
//   import androidx.core.content.FileProvider
//   import __PACKAGE__.BuildConfig            // if not already imported
//   import __UTIL_PACKAGE__.CircularFileLogger
//   import java.io.File
//
// Wire up in setupListeners()/onViewCreated():
//   binding.buttonShareLog.setOnClickListener { shareLogFile() }

private fun shareLogFile() {
    val files = CircularFileLogger.logFiles()
    if (files.isEmpty()) {
        Toast.makeText(requireContext(), "No log file found yet.", Toast.LENGTH_SHORT).show()
        return
    }
    // Copy into cacheDir so the share target gets one file with both halves in order.
    val combined = File(requireContext().cacheDir, "debug_log.txt")
    combined.writeText(CircularFileLogger.combinedLog())
    val uri = FileProvider.getUriForFile(
        requireContext(),
        "${requireContext().packageName}.fileprovider",
        combined
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Debug log — ${BuildConfig.APPLICATION_ID}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, "Share debug log"))
}
