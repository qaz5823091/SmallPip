package com.cppdesigns.smallpip

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat

class PipManager(private val rootContainer: FrameLayout) {

    private var pipWindow: FrameLayout? = null
    private var originalParent: ViewGroup? = null
    private var originalView: View? = null
    private var originalViewIndex: Int = -1
    private var originalParams: ViewGroup.LayoutParams? = null

    val isPipShown: Boolean
        get() = pipWindow != null

    fun enterPip(viewToPip: View) {
        if (pipWindow != null) {
            return // Already in PIP
        }

        originalView = viewToPip
        originalParent = viewToPip.parent as? ViewGroup
        originalParams = viewToPip.layoutParams

        originalParent?.let {
            originalViewIndex = it.indexOfChild(viewToPip)
            it.removeView(viewToPip)
        }

        val context = rootContainer.context

        pipWindow = FrameLayout(context).apply {
            // PIP Window styling
            setBackgroundColor(Color.BLACK)
            // Add a border or elevation if needed
            elevation = 20f

            // Initial Position: Bottom Right
            val layoutParams = FrameLayout.LayoutParams(
                500, // Fixed width for PIP or WRAP_CONTENT
                300  // Fixed height for PIP or WRAP_CONTENT
            )
            layoutParams.gravity = Gravity.NO_GRAVITY // We will manage position manually
            // Start at some default position (e.g. center) or keep it where it was?
            // Usually PIP starts at a specific corner. Let's start at Top-Left for simplicity then let user drag,
            // OR center it. The prompt asks for center-based movement, implies we might want to start centered?
            // "Home key exit to enter pip" -> Usually implies animation to corner.
            // I'll set initial margins to place it somewhere visible.
            layoutParams.leftMargin = 100
            layoutParams.topMargin = 100
            this.layoutParams = layoutParams

            // Add the content view
            // We might need to adjust the view's params to fit the PIP window
            val contentParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            viewToPip.layoutParams = contentParams
            addView(viewToPip)

            // --- Controls Overlay ---
            val controlsLayout = FrameLayout(context)
            controlsLayout.layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            // Close Button (X)
            val closeBtn = android.widget.TextView(context).apply {
                text = "X"
                setTextColor(Color.WHITE)
                textSize = 14f
                setPadding(16, 8, 16, 8)
                setBackgroundColor(Color.parseColor("#80000000")) // Semi-transparent black
                setOnClickListener { closePip() }
            }
            val closeParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(0, 0, 0, 0)
            }
            controlsLayout.addView(closeBtn, closeParams)

            // Restore/Return Button (Maximize)
            val restoreBtn = android.widget.TextView(context).apply {
                text = "□" // Square for maximize
                setTextColor(Color.WHITE)
                textSize = 18f
                setPadding(16, 8, 16, 8)
                setBackgroundColor(Color.parseColor("#80000000"))
                setOnClickListener { restorePip() }
            }
            val restoreParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                setMargins(0, 0, 0, 0)
            }
            controlsLayout.addView(restoreBtn, restoreParams)

            addView(controlsLayout)

            // Touch Listener for dragging
            setOnTouchListener(DraggableTouchListener())
        }

        rootContainer.addView(pipWindow)
    }

    // Restore: Go back to original view
    fun restorePip() {
        pipWindow?.let {
            it.removeView(originalView)
            rootContainer.removeView(it)
        }
        pipWindow = null

        originalView?.let { view ->
            // Restore original params
            view.layoutParams = originalParams
            originalParent?.addView(view, originalViewIndex)
        }

        cleanupReferences()
    }

    // Close: Just close the PIP, don't restore the view (it effectively disappears)
    fun closePip() {
        pipWindow?.let {
            it.removeAllViews() // Remove content including originalView
            rootContainer.removeView(it)
        }
        pipWindow = null
        // We do NOT add originalView back to originalParent.
        // It remains detached. The user would need to restart the activity or handle this state.
        // If the requirement "return to original view" meant "Close button returns to original view",
        // then I should call restorePip().
        // But usually "Close" means close. "Return" means restore.
        // I've implemented both.

        cleanupReferences()
    }

    private fun cleanupReferences() {
        originalView = null
        originalParent = null
        originalViewIndex = -1
        originalParams = null
    }

    private inner class DraggableTouchListener : View.OnTouchListener {
        private var initialTouchX: Float = 0f
        private var initialTouchY: Float = 0f
        private var initialCenterX: Float = 0f
        private var initialCenterY: Float = 0f

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY

                    // Calculate current center
                    val currentLeft = v.x
                    val currentTop = v.y
                    initialCenterX = currentLeft + v.width / 2f
                    initialCenterY = currentTop + v.height / 2f
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY

                    val newCenterX = initialCenterX + dx
                    val newCenterY = initialCenterY + dy

                    // Convert Center back to Top/Left for layout params/translation
                    // Here we update Translation or LayoutParams.
                    // FrameLayout.LayoutParams is safer for "window" dragging in a FrameLayout container.

                    val lp = v.layoutParams as FrameLayout.LayoutParams
                    val width = v.width
                    val height = v.height

                    val newLeft = newCenterX - width / 2f
                    val newTop = newCenterY - height / 2f

                    lp.leftMargin = newLeft.toInt()
                    lp.topMargin = newTop.toInt()
                    lp.gravity = Gravity.NO_GRAVITY // Ensure gravity doesn't fight us
                    v.layoutParams = lp
                    return true
                }
            }
            return false
        }
    }
}
