package `in`.nishantapps.zentithllmai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

class UrlHandlerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val appLinkData: Uri? = intent?.data
        if (appLinkData != null) {
            val path = appLinkData.path
            // path is like /download/{author}/{repo}/{filename}
            val segments = appLinkData.pathSegments
            if(segments.size >= 4 && segments[0] == "download") {
                 val author = segments[1]
                 val repo = segments[2]
                 val filename = segments[3]

                 Toast.makeText(this, "Download requested: $author/$repo/$filename", Toast.LENGTH_LONG).show()

                 // Attempt to forward to ModelDownloadActivity in NexusLLM
                 try {
                     val downloadIntent = Intent(Intent.ACTION_VIEW)
                     // Using setClassName to avoid compile time dependency if not visible directly,
                     // or usually one uses a router or knowing the component name.
                     // The package of ChatActivity was in.nishantapps.nexusllm.activities
                     // ModelDownloadActivity is likely there too.
                     downloadIntent.setClassName(this, "in.nishantapps.nexusllm.activities.ModelDownloadActivity")
                     downloadIntent.putExtra("author", author)
                     downloadIntent.putExtra("repo", repo)
                     downloadIntent.putExtra("filename", filename)
                     // Pass other needed info or flags
                     downloadIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                     startActivity(downloadIntent)
                     finish()
                 } catch(e: Exception) {
                     e.printStackTrace()
                     Toast.makeText(this, "Could not open download activity", Toast.LENGTH_SHORT).show()
                     finish()
                 }
            } else if (appLinkData.host == "oauth-callback") {
                val code = appLinkData.getQueryParameter("code")
                val state = appLinkData.getQueryParameter("state")

                if (code != null && code.isNotBlank()) {
                    // Basic validation: ensure code and state are reasonable length and format
                    if (code.length > 500 || (state != null && state.length > 500)) {
                        Toast.makeText(this, "Invalid authentication parameters", Toast.LENGTH_SHORT).show()
                        finish()
                        return
                    }
                    
                    Toast.makeText(this, "Authentication successful", Toast.LENGTH_SHORT).show()

                    try {
                        // Forward to ModelBrowserActivity for resume
                        val authIntent = Intent(Intent.ACTION_VIEW)
                        authIntent.setClassName(this, "in.nishantapps.nexusllm.activities.ModelBrowserActivity")
                        authIntent.putExtra("oauth_code", code)
                        authIntent.putExtra("oauth_state", state)
                        authIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP )

                        startActivity(authIntent)
                    } catch(e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(this, "Could not open model browser", Toast.LENGTH_SHORT).show()
                    }
                } else {
                     Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show()
                }
                finish()
            } else {
                Toast.makeText(this, "Invalid download URL", Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            finish()
        }
    }
}
