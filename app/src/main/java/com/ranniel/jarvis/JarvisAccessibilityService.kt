package com.ranniel.jarvis

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        var instance: JarvisAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    // Ações globais do sistema
    fun voltar(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun irParaInicio(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun abrirNotificacoes(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    fun abrirRecentes(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    // Rola a tela para baixo (simula deslizar o dedo de baixo para cima)
    fun rolarParaBaixo() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val startY = metrics.heightPixels * 0.75f
        val endY = metrics.heightPixels * 0.25f
        executarDeslize(x, startY, x, endY)
    }

    // Rola a tela para cima (simula deslizar o dedo de cima para baixo)
    fun rolarParaCima() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val startY = metrics.heightPixels * 0.25f
        val endY = metrics.heightPixels * 0.75f
        executarDeslize(x, startY, x, endY)
    }

    private fun executarDeslize(startX: Float, startY: Float, endX: Float, endY: Float) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }

    // Procura um texto ou botão na tela e clica nele
    fun clicarPorTexto(texto: String): Boolean {
        val rootNode = rootInActiveWindow ?: return false
        val nodes = rootNode.findAccessibilityNodeInfosByText(texto)
        for (node in nodes) {
            if (clicarNoElementoOuPai(node)) return true
        }
        return false
    }

    private fun clicarNoElementoOuPai(node: AccessibilityNodeInfo?): Boolean {
        var atual = node
        while (atual != null) {
            if (atual.isClickable) {
                return atual.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            atual = atual.parent
        }
        return false
    }
}
