package dev.poc.sdui.navigation

import dev.poc.sdui.model.NavigationCommand
import dev.poc.sdui.model.ScreenEnvelope
import dev.poc.sdui.runtime.NavigationManager

interface AndroidNavigator {
    fun push(screen: ScreenEnvelope)
    fun replace(screen: ScreenEnvelope)
    fun pop()
    fun close()
}

class AndroidNavigationManager(private val navigator: AndroidNavigator) : NavigationManager {
    override fun execute(command: NavigationCommand) = when (command) {
        is NavigationCommand.Push -> navigator.push(command.screen)
        is NavigationCommand.Replace -> navigator.replace(command.screen)
        NavigationCommand.Pop -> navigator.pop()
        NavigationCommand.Close -> navigator.close()
    }
}
