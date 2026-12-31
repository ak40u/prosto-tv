package pro.volkov.prostotv.ui

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import pro.volkov.prostotv.data.EpgRepository
import pro.volkov.prostotv.databinding.ItemChannelCardBinding
import pro.volkov.prostotv.model.Channel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChannelAdapter(
    private val epgRepository: EpgRepository,
    private val isFavorite: (String) -> Boolean,
    private val onClick: (Channel) -> Unit,
    private val onLongClick: (Channel) -> Unit
) : RecyclerView.Adapter<ChannelAdapter.VH>() {

    private val items = mutableListOf<Channel>()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun submitList(list: List<Channel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemChannelCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val channel = items[position]
        val b = holder.binding

        b.tvChannelName.text = "${channel.number}. ${channel.name}"
        b.tvFavStar.visibility = if (isFavorite(channel.id)) View.VISIBLE else View.GONE

        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 8f * b.root.resources.displayMetrics.density
            setColor(channel.badgeColor)
        }
        b.tvBadge.background = badgeBg
        b.tvBadge.text = channel.shortBadge
        b.tvBadge.visibility = View.VISIBLE

        if (!channel.logoUrl.isNullOrBlank()) {
            b.ivLogo.visibility = View.VISIBLE
            b.ivLogo.load(channel.logoUrl) {
                size(108, 108)
                listener(
                    onSuccess = { _, _ ->
                        b.tvBadge.text = ""
                    },
                    onError = { _, _ ->
                        b.ivLogo.visibility = View.GONE
                        b.tvBadge.text = channel.shortBadge
                    }
                )
            }
        } else {
            b.ivLogo.setImageDrawable(null)
            b.ivLogo.visibility = View.GONE
        }

        val nowMs = System.currentTimeMillis()
        val nowNext = epgRepository.getNowNext(channel.epgId, nowMs)
        val prog = nowNext.current
        if (prog != null) {
            b.tvEpgTitle.text = prog.title
            b.tvEpgTime.text = "${timeFormat.format(Date(prog.startMs))} - ${timeFormat.format(Date(prog.endMs))}"
            b.pbEpg.progress = (prog.progressFraction(nowMs) * 100f).toInt()
            b.pbEpg.visibility = View.VISIBLE
        } else {
            b.tvEpgTitle.text = "Прямой эфир"
            b.tvEpgTime.text = ""
            b.pbEpg.progress = 0
            b.pbEpg.visibility = View.INVISIBLE
        }

        b.cardRoot.setOnClickListener { onClick(channel) }
        b.cardRoot.setOnLongClickListener {
            onLongClick(channel)
            true
        }
    }

    class VH(val binding: ItemChannelCardBinding) : RecyclerView.ViewHolder(binding.root)
}
