package by.aprelteam.fossgram.plugins.utils

import android.view.View
import by.aprelteam.fossgram.plugins.PluginsConstants
import by.aprelteam.fossgram.plugins.PluginsController
import by.aprelteam.fossgram.plugins.hooks.MenuItemRecord
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.ItemOptions

/**
 * Native integration of plugin-contributed menu items into the client menus.
 */
object PluginMenuHelper {
    const val OPTION_BASE = 930000

    private val optionIdsByRecordKey = HashMap<String, Int>()
    private var nextOptionId = OPTION_BASE

    internal data class MessageMenuEntry(
        val record: MenuItemRecord,
        val contextData: Map<String, Any>
    )

    class MessageMenuSession internal constructor(
        private val entries: Map<Int, MessageMenuEntry>
    ) {
        fun handleOption(option: Int): Boolean {
            val entry = entries[option] ?: return false
            entry.record.executeClick(entry.contextData)
            return true
        }
    }

    @JvmStatic
    fun injectActionBarMenu(
        item: ActionBarMenuItem,
        fragment: BaseFragment,
        dialogId: Long,
        menuType: String
    ) {
        val contextData = buildContext(fragment, dialogId, null)
        val records = PluginsController.getInstance()
            .getMenuItemsForLocation(menuType, contextData)
        val shown = HashSet<Int>()
        for (record in records) {
            val option = optionId(record)
            shown.add(option)
            val cell: View = (if (item.hasSubItem(option)) {
                item.setSubItemShown(option, true)
                item.getSubItem(option)
            } else {
                item.addSubItem(option, iconRes(record), record.text.orEmpty())
            }) ?: continue
            cell.setOnClickListener {
                item.closeSubMenu()
                record.executeClick(contextData)
            }
            if (record.hasLongClick()) {
                cell.setOnLongClickListener {
                    item.closeSubMenu()
                    record.executeLongClick(contextData)
                    true
                }
            } else {
                cell.setOnLongClickListener(null)
            }
        }
        val allIds = synchronized(optionIdsByRecordKey) { optionIdsByRecordKey.values.toList() }
        for (option in allIds) {
            if (option !in shown && item.hasSubItem(option)) {
                item.setSubItemShown(option, false)
            }
        }
    }

    @JvmStatic
    fun injectMainMenu(options: ItemOptions, fragment: BaseFragment) {
        val contextData = buildContext(fragment, 0L, null)
        val records = PluginsController.getInstance()
            .getMenuItemsForLocation(PluginsConstants.MenuItemTypes.MAIN_MENU, contextData)
        if (records.isEmpty()) {
            return
        }
        options.addGap()
        for (record in records) {
            val text = record.text.orEmpty()
            val subtext = record.subtext
            if (subtext.isNullOrEmpty()) {
                options.add(iconRes(record), text, Runnable {
                    record.executeClick(contextData)
                })
            } else {
                options.add(iconRes(record), text, subtext, Runnable {
                    record.executeClick(contextData)
                })
            }
        }
    }

    @JvmStatic
    fun appendMessageMenu(
        fragment: BaseFragment,
        dialogId: Long,
        message: MessageObject?,
        icons: ArrayList<Int>,
        items: ArrayList<CharSequence>,
        options: ArrayList<Int>
    ): MessageMenuSession {
        val contextData = buildContext(fragment, dialogId, message)
        val records = PluginsController.getInstance()
            .getMenuItemsForLocation(PluginsConstants.MenuItemTypes.MESSAGE_CONTEXT_MENU, contextData)
        if (records.isEmpty()) {
            return MessageMenuSession(emptyMap())
        }
        val entries = HashMap<Int, MessageMenuEntry>()
        for (record in records) {
            val option = optionId(record)
            icons.add(iconRes(record))
            items.add(record.text.orEmpty())
            options.add(option)
            entries[option] = MessageMenuEntry(record, contextData)
        }
        return MessageMenuSession(entries)
    }

    private fun optionId(record: MenuItemRecord): Int {
        val key = record.pluginId + "\u0000" + record.itemId
        synchronized(optionIdsByRecordKey) {
            optionIdsByRecordKey[key]?.let { return it }
            val id = nextOptionId++
            optionIdsByRecordKey[key] = id
            return id
        }
    }

    private fun iconRes(record: MenuItemRecord): Int {
        return if (record.iconResId != 0) record.iconResId else R.drawable.msg_settings
    }

    private fun buildContext(
        fragment: BaseFragment,
        dialogId: Long,
        message: MessageObject?
    ): Map<String, Any> {
        val builder = MenuContextBuilder.create()
            .withCustom("fragment", fragment)
            .withAccount(fragment.currentAccount)
            .withContext(fragment.parentActivity)
        if (dialogId != 0L) {
            builder.withDialogId(dialogId)
            val controller = MessagesController.getInstance(fragment.currentAccount)
            if (dialogId > 0) {
                builder.withUser(controller.getUser(java.lang.Long.valueOf(dialogId)))
            } else {
                builder.withChat(controller.getChat(java.lang.Long.valueOf(-dialogId)))
            }
        }
        if (message != null) {
            builder.withMessage(message)
        }
        return builder.build()
    }
}
