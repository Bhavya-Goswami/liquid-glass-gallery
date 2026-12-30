package com.example.liquidglassgallery

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassButton
import com.example.liquidglass.LiquidGlassFab
import com.example.liquidglass.LiquidGlassToast
import com.example.liquidglass.LiquidGlassView

/**
 * Full-screen photo with glass chrome floating over it:
 * a back FAB, a favorite FAB and a glass info panel with action buttons.
 * All glass samples the photo [ImageView] via backdropSource.
 */
class DetailActivity : AppCompatActivity() {

    private lateinit var photo: Photo
    private lateinit var backFab: LiquidGlassFab
    private lateinit var favoriteFab: LiquidGlassFab
    private lateinit var favoriteButton: LiquidGlassButton
    private lateinit var panel: LiquidGlassView
    private lateinit var titleLabel: TextView
    private lateinit var metaLabel: TextView

    private var topInset = 0
    private var bottomInset = 0
    private var isFavorite = false

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dpF(value: Float): Float = value * resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        photo = PhotoCatalog.byId(intent.getStringExtra(EXTRA_PHOTO_ID)) ?: run {
            finish(); return
        }
        isFavorite = photo.id in Favorites.load(this)
        setContentView(buildRoot())
    }

    private fun buildRoot(): View {
        val root = FrameLayout(this)

        val image = ImageView(this).apply {
            setImageResource(photo.resId)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        root.addView(image, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        fun glassFab(iconRes: Int): LiquidGlassFab = LiquidGlassFab(this).apply {
            enableDynamicBackground = true
            backdropSource = image
            material = GlassMaterial.REGULAR
            enableShadow = true
            refractionHeight = 150f
            bevelWidth = 44f
            dispersionStrength = 0.12f
            enableSensorHighlight = true
            enableAdaptiveTint = true
            setIconResource(iconRes)
            setIconTint(Color.WHITE)
        }

        backFab = glassFab(R.drawable.ic_back).apply {
            setOnClickListener { finish() }
        }
        root.addView(backFab, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            setMargins(dp(16), dp(16), 0, 0)
        })

        favoriteFab = glassFab(R.drawable.ic_heart).apply {
            setOnClickListener { toggleFavorite() }
        }
        root.addView(favoriteFab, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            setMargins(0, dp(16), dp(16), 0)
        })

        // Bottom info panel
        titleLabel = TextView(this).apply {
            text = photo.title
            textSize = 23f
            setTextColor(Color.WHITE)
        }
        metaLabel = TextView(this).apply {
            text = "${photo.category} • ${photo.location} • ${photo.date}"
            textSize = 14f
            setTextColor(0xE6FFFFFF.toInt())
            setPadding(0, dp(4), 0, dp(16))
        }
        favoriteButton = LiquidGlassButton(this).apply {
            enableDynamicBackground = true
            backdropSource = image
            enableShadow = true
            enableSensorHighlight = true
            enableAdaptiveTint = true
            pressScale = 1.04f
            setOnClickListener { toggleFavorite() }
        }
        val shareButton = LiquidGlassButton(this).apply {
            enableDynamicBackground = true
            backdropSource = image
            material = GlassMaterial.CLEAR
            enableShadow = true
            enableSensorHighlight = true
            enableAdaptiveTint = true
            pressScale = 1.04f
            text = getString(R.string.btn_share)
            setOnClickListener { sharePhoto() }
        }
        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(favoriteButton, LinearLayout.LayoutParams(
                0, FrameLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(shareButton, LinearLayout.LayoutParams(
                0, FrameLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            })
        }
        val panelContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(20))
            addView(titleLabel)
            addView(metaLabel)
            addView(buttonRow)
        }
        panel = LiquidGlassView(this).apply {
            enableDynamicBackground = true
            backdropSource = image
            material = GlassMaterial.REGULAR
            cornerRadius = dpF(28f)
            enableShadow = true
            refractionHeight = 170f
            bevelWidth = 52f
            dispersionStrength = 0.12f
            blurAmount = 0.06f
            saturation = 150f
            enableSensorHighlight = true
            enableAdaptiveTint = true
            addView(panelContent, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            glassAppearanceListener = { overLight ->
                val fg = if (overLight) Color.BLACK else Color.WHITE
                titleLabel.setTextColor(fg)
                metaLabel.setTextColor(if (overLight) 0xCC000000.toInt() else 0xE6FFFFFF.toInt())
            }
        }
        root.addView(panel, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.BOTTOM
            setMargins(dp(16), 0, dp(16), dp(16))
        })

        // Bundled Roboto everywhere (see AppFonts), medium for title + buttons.
        AppFonts.applyToAll(root)
        titleLabel.typeface = AppFonts.medium(this)
        AppFonts.applyMedium(favoriteButton)
        AppFonts.applyMedium(shareButton)

        updateFavoriteUi()

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topInset = bars.top
            bottomInset = bars.bottom
            (backFab.layoutParams as FrameLayout.LayoutParams)
                .setMargins(dp(16), topInset + dp(16), 0, 0)
            (favoriteFab.layoutParams as FrameLayout.LayoutParams)
                .setMargins(0, topInset + dp(16), dp(16), 0)
            (panel.layoutParams as FrameLayout.LayoutParams)
                .setMargins(dp(16), 0, dp(16), bottomInset + dp(16))
            insets
        }
        return root
    }

    private fun updateFavoriteUi() {
        favoriteButton.text = getString(
            if (isFavorite) R.string.btn_favorited else R.string.btn_favorite)
        favoriteFab.setIconTint(if (isFavorite) 0xFFFF4D6D.toInt() else Color.WHITE)
        if (isFavorite) {
            favoriteFab.setGlassTint(0xFFFF375F.toInt(), 0.35f)
        } else {
            favoriteFab.setGlassTint(Color.TRANSPARENT, 0f)
        }
    }

    private fun toggleFavorite() {
        isFavorite = Favorites.toggle(this, photo.id)
        updateFavoriteUi()
        LiquidGlassToast.makeText(
            this,
            getString(
                if (isFavorite) R.string.toast_favorite_added
                else R.string.toast_favorite_removed
            ),
            LiquidGlassToast.LENGTH_SHORT
        ).setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, dp(190)).show()
    }

    private fun sharePhoto() {
        val text = "${photo.title} — ${photo.location} (${photo.date})\nvia Liquid Gallery"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, photo.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.btn_share)))
        } catch (e: ActivityNotFoundException) {
            LiquidGlassToast.makeText(this, getString(R.string.toast_shared),
                LiquidGlassToast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_PHOTO_ID = "photo_id"
    }
}
