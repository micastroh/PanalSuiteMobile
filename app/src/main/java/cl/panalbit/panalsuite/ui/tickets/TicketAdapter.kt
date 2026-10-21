package cl.panalbit.panalsuite.ui.tickets

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import cl.panalbit.panalsuite.databinding.ItemTicketBinding
import cl.panalbit.panalsuite.domain.Ticket
import cl.panalbit.panalsuite.ui.common.colorRes
import cl.panalbit.panalsuite.ui.common.label
import cl.panalbit.panalsuite.ui.common.toDisplayDate

class TicketAdapter(
    private val onTicketClick: (Ticket) -> Unit
) : ListAdapter<Ticket, TicketAdapter.TicketViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val binding = ItemTicketBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TicketViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TicketViewHolder(
        private val binding: ItemTicketBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(ticket: Ticket) = with(binding) {
            val context = root.context

            tvId.text = ticket.id
            tvDescription.text = ticket.description
            tvBranch.text = "${ticket.branch} · ${ticket.category}"
            tvUpdated.text = ticket.updatedAt.toDisplayDate()

            tvStatus.text = ticket.status.label()
            tvStatus.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, ticket.status.colorRes()))

            tvPriority.text = ticket.priority.label()
            tvPriority.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, ticket.priority.colorRes()))

            viewPriorityBar.setBackgroundColor(
                ContextCompat.getColor(context, ticket.priority.colorRes())
            )

            root.setOnClickListener { onTicketClick(ticket) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Ticket>() {
        override fun areItemsTheSame(oldItem: Ticket, newItem: Ticket) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Ticket, newItem: Ticket) = oldItem == newItem
    }
}