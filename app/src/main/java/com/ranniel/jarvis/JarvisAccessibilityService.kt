package com.ranniel.jarvis

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class JarvisAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Aqui o serviço consegue ler eventos e elementos da tela
    }

    override fun onInterrupt() {
        // Necessário implementar
    }
}
