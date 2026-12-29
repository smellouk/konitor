package com.smellouk.konitordemo.issues

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.smellouk.konitor.issues.Issue
import com.smellouk.konitor.issues.IssueType
import com.smellouk.konitor.issues.Severity
import com.smellouk.konitordemo.R
import java.text.DateFormat
import java.util.Date

internal class IssueAdapter(private val issues: List<Issue>) : RecyclerView.Adapter<IssueAdapter.Holder>() {

    private val timeFormat = DateFormat.getTimeInstance(DateFormat.MEDIUM)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_issue, parent, false))

    override fun getItemCount(): Int = issues.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val issue = issues[position]
        val context = holder.itemView.context
        holder.severityBar.setBackgroundColor(ContextCompat.getColor(context, colorOf(issue.severity)))
        holder.header.setTextColor(ContextCompat.getColor(context, colorOf(issue.type)))
        holder.header.text = context.getString(
            R.string.issues_header,
            issue.type.name,
            issue.severity.name,
            timeFormat.format(Date(issue.timestampMs))
        )
        holder.message.text = issue.message

        val details = listOfNotNull(
            issue.durationMs?.let { "$it ms" },
            issue.threadName?.let { "thread: $it" }
        ) + issue.details.map { (key, value) -> "$key: $value" }
        holder.details.text = details.joinToString(", ")
        holder.details.visibility = if (details.isEmpty()) View.GONE else View.VISIBLE
    }

    @ColorRes
    private fun colorOf(severity: Severity): Int = when (severity) {
        Severity.CRITICAL -> R.color.konitor_red
        Severity.ERROR -> R.color.konitor_peach
        Severity.WARNING -> R.color.konitor_yellow
        Severity.INFO -> R.color.konitor_green
    }

    @ColorRes
    private fun colorOf(type: IssueType): Int = when (type) {
        IssueType.ANR,
        IssueType.CRASH -> R.color.konitor_red
        IssueType.DROPPED_FRAME -> R.color.konitor_yellow
        IssueType.SLOW_SPAN,
        IssueType.SLOW_COLD_START,
        IssueType.SLOW_WARM_START,
        IssueType.SLOW_HOT_START -> R.color.konitor_blue
        IssueType.MEMORY_PRESSURE,
        IssueType.NEAR_OOM -> R.color.konitor_purple
        IssueType.STRICT_VIOLATION -> R.color.konitor_teal
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val severityBar: View = view.findViewById(R.id.severityBar)
        val header: TextView = view.findViewById(R.id.issueHeader)
        val message: TextView = view.findViewById(R.id.issueMessage)
        val details: TextView = view.findViewById(R.id.issueDetails)
    }
}
