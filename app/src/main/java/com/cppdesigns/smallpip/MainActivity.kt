package com.cppdesigns.smallpip

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var pipManager: PipManager
    private lateinit var pipContent: TextView
    private lateinit var pipButton: Button
    private lateinit var rootContainer: FrameLayout

    private var originalPipContentParams: ViewGroup.LayoutParams? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootContainer = findViewById(R.id.root_container)
        pipContent = findViewById(R.id.pip_content)
        pipButton = findViewById(R.id.pip_button)

        pipManager = PipManager(rootContainer)

        pipButton.setOnClickListener {
            pipManager.enterPip(pipContent)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // If custom in-app PiP is active, exit it first to restore the view
            if (pipManager.isPipShown) {
                pipManager.restorePip()
            }

            // Calculate source rect for smooth transition
            val sourceRectHint = Rect()
            pipContent.getGlobalVisibleRect(sourceRectHint)

            val width = if (pipContent.width > 0) pipContent.width else 100
            val height = if (pipContent.height > 0) pipContent.height else 100
            val aspectRatio = Rational(width, height)

            val params = PictureInPictureParams.Builder()
                .setAspectRatio(aspectRatio)
                .setSourceRectHint(sourceRectHint)
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            // Enter PiP:
            // 1. Hide non-essential UI
            pipButton.visibility = View.GONE
            // Optional: Hide action bar if you have one
            supportActionBar?.hide()

            // 2. Make the pipContent fill the entire PiP window
            originalPipContentParams = pipContent.layoutParams
            
            // We need to change the layout params to match parent.
            // Since the parent is LinearLayout, we set width/height to match parent.
            val newParams = pipContent.layoutParams
            newParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            newParams.height = ViewGroup.LayoutParams.MATCH_PARENT
            pipContent.layoutParams = newParams
            
            // Note: If the root container has padding or the LinearLayout has padding/other views taking space,
            // they might still be visible.
            // For a perfect "only this view" effect, we might need to hide other siblings 
            // or ensure the parent container doesn't restrict it. 
            // Given the simple layout (LinearLayout -> TextView + Button), hiding Button + Match Parent should work well.

        } else {
            // Exit PiP: Restore everything
            pipButton.visibility = View.VISIBLE
            supportActionBar?.show()

            if (originalPipContentParams != null) {
                pipContent.layoutParams = originalPipContentParams
            }
        }
    }
}
