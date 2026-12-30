package com.example.liquidglassgallery

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

/** Two-column photo grid. Items are built in code; tapping opens the detail screen. */
class PhotoAdapter(
    private val onPhotoClick: (Photo) -> Unit,
    private val onFavoriteClick: (Photo) -> Unit
) : RecyclerView.Adapter<PhotoAdapter.ViewHolder>() {

    var favoriteIds: Set<String> = emptySet()
    private var items: List<Photo> = emptyList()
    private var density = 1f

    fun submit(list: List<Photo>) {
        items = list
        notifyDataSetChanged()
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    // Child order in the item root: image, bottom scrim, title, heart badge, heart icon.
    inner class ViewHolder(root: FrameLayout) : RecyclerView.ViewHolder(root) {
        val image: ImageView = root.getChildAt(0) as ImageView
        val title: TextView = root.getChildAt(2) as TextView
        val heartBadge: ImageView = root.getChildAt(3) as ImageView
        val heartIcon: ImageView = root.getChildAt(4) as ImageView
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        density = parent.resources.displayMetrics.density
        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0x8C000000.toInt())
        }
        val root = FrameLayout(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT, dp(196)
            )
            // Rounded corners for the photo card (API 31+; square below that).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: android.graphics.Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, dp(14).toFloat())
                    }
                }
                clipToOutline = true
            }
        }
        val image = ImageView(parent.context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        // Gradient scrim so the white title stays readable over bright photos.
        val scrim = View(parent.context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(0x99000000.toInt(), 0x00000000)
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(72)
            ).apply { gravity = Gravity.BOTTOM }
        }
        val title = TextView(parent.context).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = AppFonts.medium(context)
            setShadowLayer(8f, 0f, 2f, 0xCC000000.toInt())
            maxLines = 1
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.START
                setMargins(dp(12), 0, dp(12), dp(10))
            }
        }
        val heartBadge = ImageView(parent.context).apply {
            background = badgeBg
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = FrameLayout.LayoutParams(dp(30), dp(30)).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(0, dp(8), dp(8), 0)
            }
        }
        val heartIcon = ImageView(parent.context).apply {
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_heart))
            setColorFilter(0xFFFF4D6D.toInt())
            setPadding(dp(7), dp(7), dp(7), dp(7))
            layoutParams = FrameLayout.LayoutParams(dp(30), dp(30)).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(0, dp(8), dp(8), 0)
            }
        }
        root.addView(image); root.addView(scrim); root.addView(title)
        root.addView(heartBadge); root.addView(heartIcon)
        return ViewHolder(root)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val photo = items[position]
        val isFavorite = photo.id in favoriteIds
        holder.image.setImageResource(photo.resId)
        holder.title.text = photo.title
        holder.heartBadge.visibility = if (isFavorite) View.VISIBLE else View.INVISIBLE
        holder.heartIcon.visibility = if (isFavorite) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onPhotoClick(photo) }
        holder.heartIcon.setOnClickListener { onFavoriteClick(photo) }
        holder.heartBadge.setOnClickListener { onFavoriteClick(photo) }
    }

    override fun getItemCount(): Int = items.size
}
