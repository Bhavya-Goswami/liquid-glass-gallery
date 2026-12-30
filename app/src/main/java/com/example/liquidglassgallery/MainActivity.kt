package com.example.liquidglassgallery

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassChip
import com.example.liquidglass.LiquidGlassChipGroup
import com.example.liquidglass.LiquidGlassDialogBuilder
import com.example.liquidglass.LiquidGlassTabBar
import com.example.liquidglass.LiquidGlassToast
import com.example.liquidglass.LiquidGlassView

/**
 * Liquid Gallery — home screen.
 *
 * Layout (all glass floats over the scrolling [RecyclerView]):
 *  - a glass search pill ([LiquidGlassView] wrapping an EditText)
 *  - a single-selection glass filter chip group ([LiquidGlassChipGroup])
 *  - a floating glass tab bar ([LiquidGlassTabBar]) at the bottom
 *
 * Every glass view sets backdropSource = the RecyclerView and
 * enableDynamicBackground = true, otherwise the backdrop is captured once
 * and the refraction freezes while scrolling (the library's #1 gotcha).
 *
 * A dimmed photo sits behind everything so the glass over the header area
 * refracts a real image instead of the black window background, and the
 * grid's top/bottom padding is inset-aware so the first row never slides
 * underneath the chips or the dock.
 */
class MainActivity : AppCompatActivity() {

    private var category = PhotoCatalog.CAT_ALL
    private var query = ""
    private var currentTab = 0
    private var favoriteIds: Set<String> = emptySet()

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: PhotoAdapter
    private lateinit var header: LinearLayout
    private lateinit var countLabel: TextView
    private lateinit var searchGlass: LiquidGlassView
    private lateinit var searchInput: EditText
    private lateinit var searchIcon: ImageView
    private lateinit var clearSearch: TextView
    private lateinit var chipsScroller: HorizontalScrollView
    private lateinit var tabBar: LiquidGlassTabBar
    private lateinit var emptyLabel: TextView

    private var topInset = 0
    private var bottomInset = 0

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dpF(value: Float): Float = value * resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        favoriteIds = Favorites.load(this)
        setContentView(buildRoot())
        applyFilters()
    }

    override fun onResume() {
        super.onResume()
        favoriteIds = Favorites.load(this)
        adapter.favoriteIds = favoriteIds
        applyFilters()
    }

    // ------------------------------------------------------------------ UI

    private fun buildRoot(): View {
        val root = FrameLayout(this)

        // 0. Dimmed backdrop photo behind everything: the glass in the header
        //    area samples this instead of an empty black void.
        val backdrop = ImageView(this).apply {
            setImageResource(R.drawable.photo_prism_facets)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.5f
        }
        root.addView(backdrop, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // 1. The photo grid — this is the backdrop every glass view refracts.
        recycler = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2)
            setPadding(dp(8), dp(216), dp(8), dp(132))
            clipToPadding = false
            addItemDecoration(object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: android.graphics.Rect, view: View,
                    parent: RecyclerView, state: RecyclerView.State
                ) {
                    val side = dp(4)
                    outRect.set(side, side, side, side)
                }
            })
        }
        adapter = PhotoAdapter(
            onPhotoClick = { photo ->
                startActivity(
                    Intent(this, DetailActivity::class.java)
                        .putExtra(DetailActivity.EXTRA_PHOTO_ID, photo.id)
                )
            },
            onFavoriteClick = { photo ->
                val nowFavorite = Favorites.toggle(this, photo.id)
                favoriteIds = Favorites.load(this)
                adapter.favoriteIds = favoriteIds
                applyFilters()
                showGlassToast(
                    getString(
                        if (nowFavorite) R.string.toast_favorite_added
                        else R.string.toast_favorite_removed
                    )
                )
            }
        )
        recycler.adapter = adapter
        root.addView(recycler, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Soft scrim behind the header so titles stay readable over any photo.
        val scrim = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xB3000000.toInt(), 0x00000000)
            )
        }
        root.addView(scrim, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(220)).apply {
            gravity = Gravity.TOP
        })

        // 2. Header text
        countLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(0xD9FFFFFF.toInt())
        }
        header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = getString(R.string.app_name)
                textSize = 28f
                setTextColor(Color.WHITE)
                setShadowLayer(10f, 0f, 2f, 0x99000000.toInt())
            })
            addView(countLabel)
        }
        root.addView(header, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            setMargins(dp(20), dp(16), dp(20), 0)
        })

        // 3. Glass search pill
        searchIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_search)
            setColorFilter(Color.WHITE)
        }
        searchInput = EditText(this).apply {
            hint = getString(R.string.search_hint)
            setHintTextColor(0xB3FFFFFF.toInt())
            setTextColor(Color.WHITE)
            textSize = 17f
            isSingleLine = true
            background = null
            setPadding(dp(10), 0, 0, 0)
        }
        clearSearch = TextView(this).apply {
            text = "×"
            textSize = 22f
            setTextColor(Color.WHITE)
            visibility = View.GONE
            setPadding(dp(8), 0, 0, 0)
            contentDescription = getString(R.string.clear_search)
            setOnClickListener {
                searchInput.text.clear()
                searchInput.clearFocus()
            }
        }
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), 0, dp(12), 0)
            addView(searchIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
            addView(searchInput, LinearLayout.LayoutParams(
                0, FrameLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(clearSearch, LinearLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
        searchGlass = LiquidGlassView(this).apply {
            enableDynamicBackground = true
            backdropSource = recycler
            material = GlassMaterial.REGULAR
            cornerRadius = dpF(28f)
            glassTint = 0x2EFFFFFF.toInt()
            enableShadow = true
            refractionHeight = 140f
            bevelWidth = 40f
            dispersionStrength = 0.12f
            blurAmount = 0.06f
            saturation = 150f
            enableSensorHighlight = true
            enableAdaptiveTint = true
            addView(searchRow, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            glassAppearanceListener = { overLight ->
                val fg = if (overLight) Color.BLACK else Color.WHITE
                searchIcon.setColorFilter(fg)
                searchInput.setTextColor(fg)
                searchInput.setHintTextColor(if (overLight) 0x8C000000.toInt() else 0xB3FFFFFF.toInt())
                clearSearch.setTextColor(fg)
            }
        }
        root.addView(searchGlass, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(56)
        ).apply {
            gravity = Gravity.TOP
            setMargins(dp(20), dp(96), dp(20), 0)
        })

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim().orEmpty()
                clearSearch.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
                applyFilters()
            }
        })

        // 4. Glass filter chips (single selection, horizontally scrollable)
        val chipGroup = LiquidGlassChipGroup(this).apply {
            isSingleLine = true
            isSingleSelection = true
            isSelectionRequired = true
        }
        PhotoCatalog.categories.forEachIndexed { index, name ->
            chipGroup.addView(LiquidGlassChip(this).apply {
                text = name
                isCheckable = true
                isChecked = index == 0
            })
        }
        // Backdrop must be pushed AFTER the chips exist (group forwards it to each chip).
        chipGroup.enableDynamicBackground = true
        chipGroup.backdropSource = recycler
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val chip = checkedIds.firstOrNull()?.let {
                group.findViewById<View>(it) as? LiquidGlassChip
            }
            category = chip?.text?.toString() ?: PhotoCatalog.CAT_ALL
            applyFilters()
        }
        chipsScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chipGroup)
        }
        root.addView(chipsScroller, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(44)
        ).apply {
            gravity = Gravity.TOP
            setMargins(dp(20), dp(164), dp(20), 0)
        })

        // 5. Empty state
        emptyLabel = TextView(this).apply {
            textSize = 17f
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 2f, 0xCC000000.toInt())
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(32), 0, dp(32), 0)
        }
        root.addView(emptyLabel, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // 6. Floating glass tab bar
        val tabTitles = listOf(
            getString(R.string.tab_library),
            getString(R.string.tab_favorites),
            getString(R.string.tab_about)
        )
        val tabIcons = listOf(
            R.drawable.ic_tab_photos, R.drawable.ic_heart, R.drawable.ic_tab_info
        )
        tabBar = LiquidGlassTabBar(this).apply {
            enableDynamicBackground = true
            backdropSource = recycler
            cornerRadius = dpF(34f)
            glassTint = 0x26FFFFFF.toInt()
            enableShadow = true
            enableSensorHighlight = true
            enableAdaptiveTint = true
            refractionHeight = 160f
            bevelWidth = 48f
            dispersionStrength = 0.12f
            // iOS blue for the selected tab: readable on the pale droplet
            // over bright photos (white-on-white was the old look).
            selectedTintColor = 0xFF007AFF.toInt()
            setTabs(tabTitles.zip(tabIcons) { title, iconRes ->
                LiquidGlassTabBar.TabItem(
                    title,
                    ContextCompat.getDrawable(this@MainActivity, iconRes)
                )
            })
            onTabSelected = { index ->
                if (index == 2) {
                    // About is an action (opens a dialog), not a page: snap back.
                    val previous = currentTab
                    post { if (selectedIndex == 2) selectedIndex = previous }
                    showAboutDialog()
                } else {
                    currentTab = index
                    applyFilters()
                }
            }
        }
        root.addView(tabBar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(66)
        ).apply {
            gravity = Gravity.BOTTOM
            setMargins(dp(20), 0, dp(20), dp(20))
        })

        // Bundled Roboto everywhere, including inside the library widgets
        // (their labels ask for "sans-serif-medium", which some devices'
        // custom system font remaps to a serif face).
        AppFonts.applyToAll(root)
        AppFonts.applyMedium(tabBar)
        AppFonts.applyMedium(chipsScroller)
        AppFonts.applyMedium(searchGlass)
        (header.getChildAt(0) as TextView).typeface = AppFonts.medium(this)
        countLabel.typeface = AppFonts.regular(this)

        // Keep the floating chrome clear of the status / navigation bars,
        // and push the grid's first row below the header stack.
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topInset = bars.top
            bottomInset = bars.bottom
            layoutChrome()
            insets
        }
        return root
    }

    private fun layoutChrome() {
        (header.layoutParams as FrameLayout.LayoutParams)
            .setMargins(dp(20), topInset + dp(16), dp(20), 0)
        (searchGlass.layoutParams as FrameLayout.LayoutParams)
            .setMargins(dp(20), topInset + dp(96), dp(20), 0)
        (chipsScroller.layoutParams as FrameLayout.LayoutParams)
            .setMargins(dp(20), topInset + dp(164), dp(20), 0)
        (tabBar.layoutParams as FrameLayout.LayoutParams)
            .setMargins(dp(20), 0, dp(20), bottomInset + dp(20))
        // First row starts below the chips; last row can scroll clear of the dock.
        recycler.setPadding(
            dp(8), topInset + dp(212), dp(8), bottomInset + dp(116)
        )
    }

    // -------------------------------------------------------------- logic

    private fun applyFilters() {
        if (!::adapter.isInitialized) return
        if (::recycler.isInitialized && recycler.isComputingLayout) {
            // notifyDataSetChanged during a layout pass throws; retry next frame.
            recycler.post { applyFilters() }
            return
        }
        val filtered = PhotoCatalog.photos.filter { photo ->
            (currentTab != 1 || photo.id in favoriteIds) &&
                (category == PhotoCatalog.CAT_ALL || photo.category == category) &&
                (query.isEmpty() ||
                    photo.title.contains(query, ignoreCase = true) ||
                    photo.location.contains(query, ignoreCase = true) ||
                    photo.category.contains(query, ignoreCase = true) ||
                    photo.tags.contains(query, ignoreCase = true))
        }
        adapter.favoriteIds = favoriteIds
        adapter.submit(filtered)
        countLabel.text =
            if (filtered.size == 1) "1 photo" else "${filtered.size} photos"
        emptyLabel.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        emptyLabel.text = getString(
            if (currentTab == 1 && query.isEmpty() && category == PhotoCatalog.CAT_ALL)
                R.string.empty_favorites
            else
                R.string.empty_message
        )
    }

    private fun showAboutDialog() {
        try {
            LiquidGlassDialogBuilder(this)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_body)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        } catch (e: Exception) {
            // Never let the About tab take the app down.
            showGlassToast(getString(R.string.about_title))
        }
    }

    private fun showGlassToast(text: CharSequence) {
        LiquidGlassToast.makeText(this, text, LiquidGlassToast.LENGTH_SHORT)
            .setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, dp(140))
            .show()
    }
}
