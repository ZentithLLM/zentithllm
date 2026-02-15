package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import `in`.nishantapps.nexusllm.models.OnboardingItem
import `in`.nishantapps.nexusllm.R

class OnboardingAdapter(
    onboardingItems: MutableList<OnboardingItem>,
    listener: OnboardingListener
) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {
    private val onboardingItems: MutableList<OnboardingItem>
    private val listener: OnboardingListener

    interface OnboardingListener {
        fun onNext(position: Int)
        fun onSkip()
        fun onFinish()
    }

    init {
        this.onboardingItems = onboardingItems
        this.listener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        val view: View = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.onboarding_item, parent, false)
        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        val item: OnboardingItem = onboardingItems.get(position)
        holder.bind(item, position)
    }

    override fun getItemCount(): Int {
        return onboardingItems.size
    }

    inner class OnboardingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView
        private val titleText: TextView
        private val descriptionText: TextView
        private val btnNext: MaterialButton
        private val btnSkip: MaterialButton
        private val indicatorLayout: LinearLayout

        init {
            imageView = itemView.findViewById<ImageView>(R.id.onboardingImage)
            titleText = itemView.findViewById<TextView>(R.id.titleText)
            descriptionText = itemView.findViewById<TextView>(R.id.descriptionText)
            btnNext = itemView.findViewById<MaterialButton>(R.id.btnNext)
            btnSkip = itemView.findViewById<MaterialButton>(R.id.btnSkip)
            indicatorLayout = itemView.findViewById<LinearLayout>(R.id.indicatorLayout)
        }

        fun bind(item: OnboardingItem, position: Int) {
            imageView.setImageResource(item.imageResource)
            titleText.setText(item.title)
            descriptionText.setText(item.description)

            // Update button text for last item
            val isLastItem = position == onboardingItems.size - 1
            btnNext.setText(if (isLastItem) R.string.onboarding_get_started else R.string.onboarding_next)

            // Show/hide skip button
            btnSkip.setVisibility(if (isLastItem) View.GONE else View.VISIBLE)

            // Set up click listeners
            btnNext.setOnClickListener {
                if (isLastItem) {
                    listener.onFinish()
                } else {
                    listener.onNext(position)
                }
            }

            btnSkip.setOnClickListener { listener.onSkip() }

            // Create indicators
            updateIndicators(position)
        }

        private fun updateIndicators(currentPosition: Int) {
            indicatorLayout.removeAllViews()

            for (i in onboardingItems.indices) {
                val indicator = View(itemView.getContext())
                val params = LinearLayout.LayoutParams(
                    if (i == currentPosition) 32 else 24,
                    if (i == currentPosition) 32 else 24
                )
                params.setMargins(8, 0, 8, 0)
                indicator.setLayoutParams(params)

                // Set background drawable
                if (i == currentPosition) {
                    indicator.setBackgroundResource(R.drawable.indicator_active)
                } else {
                    indicator.setBackgroundResource(R.drawable.indicator_inactive)
                }

                indicatorLayout.addView(indicator)
            }
        }
    }
}
