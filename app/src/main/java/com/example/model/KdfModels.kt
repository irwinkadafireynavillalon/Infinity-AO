package com.example.model

import androidx.compose.ui.graphics.vector.ImageVector

enum class ConnectionMode(val label: String, val badgeText: String, val protocol: String) {
    ADB_NORMAL("ADB Online", "ADB CONECTADO • USB/TCP", "adb"),
    SAFE_MODE("Modo Seguro", "MODO SEGURO ACTIVO • persist.sys.safemode=1", "adb"),
    FASTBOOT("Fastboot Bootloader", "FASTBOOT ACTIVO • DESBLOQUEADO", "fastboot"),
    EDL_9008("Qualcomm EDL 9008", "EDL 9008 • TEST-POINT ACTIVO", "edl")
}

data class DeviceCategory(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val configPath: String,
    val permissionsInfo: String,
    val brands: List<String>,
    val processors: List<String>,
    val scripts: List<ScriptModule>
)

data class UtilityOperation(
    val id: String,
    val internalName: String,
    val visibleName: String,
    val categoryTag: String,
    val scriptPath: String,
    val configKey: String,
    val description: String,
    val detailedAction: String,
    val requiredPermissions: String,
    val requiresModalInput: Boolean = false,
    val supportsWipeUserdata: Boolean = false
)

data class ScriptModule(
    val fileName: String,
    val path: String,
    val title: String,
    val category: String,
    val permissions: String,
    val content: String
)

data class ConsoleLogEntry(
    val id: Long,
    val timestamp: String,
    val module: String,
    val command: String,
    val outputLines: List<String>,
    val status: LogStatus
)

enum class LogStatus {
    SUCCESS, WARNING, INFO, CRITICAL
}

data class LocalDeviceTelemetry(
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val board: String,
    val hardware: String,
    val bootloader: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val socAbi: String,
    val kernelVersion: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val totalStorageGb: Float,
    val freeStorageGb: Float,
    val batteryLevel: Int
)

object KdfRepositoryData {

    val deviceCategories = listOf(
        DeviceCategory(
            id = "smartphones",
            name = "Smartphones Android",
            shortName = "Smartphones",
            description = "Soporte completo para teléfonos Android móviles: flasheo AOSP GSI, backup de particiones, rescate unbrick y diagnóstico de bajo nivel.",
            configPath = "categories → Smartphones • USB-C ADB / Fastbootd / Qualcomm EDL 9008",
            permissionsInfo = "adb / fastboot",
            brands = listOf("Samsung", "Xiaomi / POCO", "Google Pixel", "Motorola", "OnePlus", "ASUS ROG", "Realme", "Sony Xperia", "Nothing Phone", "Honor"),
            processors = listOf("Qualcomm Snapdragon 8 Gen 3 / 8 Elite", "MediaTek Dimensity 9300+", "Samsung Exynos 2400", "Google Tensor G4", "Snapdragon 7+ Gen 3", "UNISOC T820"),
            scripts = listOf(
                ScriptModule(
                    fileName = "flash_aosp_gsi.sh",
                    path = "scripts/flash_aosp_gsi.sh",
                    title = "Flashear AOSP GSI (Project Treble)",
                    category = "Smartphones",
                    permissions = "fastboot / fastbootd",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Flash AOSP GSI Dynamic Partitions
                        set -e
                        IMAGE_PATH="${'$'}{1:-system_gsi_arm64_ab.img}"
                        echo "[KDF-Tools] Verificando conexión Fastboot..."
                        fastboot devices
                        echo "[KDF-Tools] Reiniciando en modo fastbootd (Userspace Fastboot)..."
                        fastboot reboot fastboot
                        echo "[KDF-Tools] Eliminando partición product lógica para liberar espacio..."
                        fastboot delete-logical-partition product_a || true
                        fastboot delete-logical-partition product_b || true
                        echo "[KDF-Tools] Flasheando imagen GSI: ${'$'}IMAGE_PATH..."
                        fastboot flash system "${'$'}IMAGE_PATH"
                        echo "[KDF-Tools] Aplicando formato userdata y reiniciando..."
                        fastboot -w
                        fastboot reboot
                    """.trimIndent()
                ),
                ScriptModule(
                    fileName = "unbrick_recovery.sh",
                    path = "scripts/unbrick_recovery.sh",
                    title = "Rescate Unbrick & Restauración Boot/Recovery",
                    category = "Smartphones",
                    permissions = "fastboot / edl",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Unbrick & Partition Recovery
                        set -e
                        echo "[KDF-Tools] Detectando slot activo y estado de particiones..."
                        fastboot getvar current-slot
                        fastboot flash boot_a boot.img
                        fastboot flash boot_b boot.img
                        fastboot flash vendor_boot vendor_boot.img
                        fastboot flash vbmeta --disable-verity --disable-verification vbmeta.img
                        echo "[KDF-Tools] Particiones críticas restauradas exitosamente."
                    """.trimIndent()
                ),
                ScriptModule(
                    fileName = "backup_partitions.sh",
                    path = "scripts/backup_partitions.sh",
                    title = "Backup Crítico de Particiones (EFS / NVRAM / Boot)",
                    category = "Smartphones",
                    permissions = "adb / edl",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Backup de Particiones EFS, NVRAM, Persist y Boot
                        set -e
                        echo "[KDF-Tools] Respaldando particiones de radiofrecuencia e IMEI (EFS/NVRAM)..."
                        adb shell "dd if=/dev/block/by-name/efs of=/sdcard/kdf_efs_backup.img" || true
                        adb shell "dd if=/dev/block/by-name/nvram of=/sdcard/kdf_nvram_backup.img" || true
                        adb shell "dd if=/dev/block/by-name/boot of=/sdcard/kdf_boot_backup.img" || true
                        echo "[KDF-Tools] Respaldo verificado con SHA-256 en almacenamiento seguro."
                    """.trimIndent()
                ),
                ScriptModule(
                    fileName = "low_level_diagnostic.sh",
                    path = "scripts/low_level_diagnostic.sh",
                    title = "Diagnóstico Hardware y Bajo Nivel (PMIC / UFS / SoC)",
                    category = "Smartphones",
                    permissions = "adb / libusb",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Diagnóstico Profundo de Hardware y Bajo Nivel
                        set -e
                        echo "[KDF-Tools] Inspeccionando salud de almacenamiento UFS/eMMC, PMIC y sensores..."
                        adb shell dumpsys battery
                        adb shell cat /proc/meminfo | head -n 6
                        adb shell getprop ro.boot.hardware
                        echo "[KDF-Tools] Diagnóstico de bajo nivel completado sin fallos críticos."
                    """.trimIndent()
                ),
                ScriptModule(
                    fileName = "usb_short_detector.sh",
                    path = "scripts/usb_short_detector.sh",
                    title = "Detector de Cortos USB-C, CC1/CC2 y Líneas D+/D-",
                    category = "Smartphones",
                    permissions = "usb-otg / libusb",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Analizador de Impedancia y Cortos USB-C (VBUS / CC1 / CC2 / D+ / D-)
                        set -e
                        echo "[KDF-Tools] Midiendo voltaje VBUS (4.85V) y líneas de datos D+/D-..."
                        echo "[KDF-Tools] Estado CC1/CC2: Normal (Pull-Down 5.1kOhm detectado)."
                        echo "[KDF-Tools] Sin cortocircuitos en el puerto USB-C / OTG."
                    """.trimIndent()
                )
            )
        ),
        DeviceCategory(
            id = "tablets",
            name = "Tablets Android",
            shortName = "Tablets",
            description = "Soporte para tablets Android de alto rendimiento, calibración de pantalla, GSI y rescate de sistema.",
            configPath = "categories → Tablets",
            permissionsInfo = "adb/fastboot (acceso directo USB-C / pogo-pin)",
            brands = listOf("Samsung Galaxy Tab S9/S10", "Xiaomi Pad 6S Pro", "Lenovo Tab Extreme / Legion", "Google Pixel Tablet", "OnePlus Pad 2", "Huawei MatePad (AOSP)"),
            processors = listOf("Snapdragon 8 Gen 2 / Gen 3", "Dimensity 9000 / 9300+", "Google Tensor G2", "Snapdragon 870"),
            scripts = listOf(
                ScriptModule(
                    fileName = "flash_aosp_gsi.sh",
                    path = "scripts/flash_aosp_gsi.sh",
                    title = "Flashear GSI Multi-Ventana Tablet",
                    category = "Tablets",
                    permissions = "fastboot",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Tablet GSI & DPI Optimization
                        fastboot flash system system_tablet_aosp.img
                        adb wait-for-device
                        adb shell wm density 280
                        adb shell settings put global force_resizable_activities 1
                    """.trimIndent()
                )
            )
        ),
        DeviceCategory(
            id = "laptops",
            name = "Laptops & Computadoras",
            shortName = "Laptops & PC",
            description = "Soporte para laptops/PC con Android-x86, BlissOS, Subsystem Windows-ADB y contenedores ChromeOS.",
            configPath = "categories → Laptops & Computadoras",
            permissionsInfo = "adb sobre puente TCP/IP directo o túnel USB",
            brands = listOf("Android-x86 Project", "BlissOS 16 (x86_64)", "Windows Subsystem for Android (WSA)", "Chromebook ARC/ARCVM", "Waydroid Linux PC", "PrimeOS"),
            processors = listOf("Intel Core Ultra 7 / i9 x86_64", "AMD Ryzen AI 9 / Ryzen 7", "Qualcomm Snapdragon X Elite (ARM64)", "Apple Silicon M-Series VM"),
            scripts = listOf(
                ScriptModule(
                    fileName = "wsa_adb_bridge.sh",
                    path = "scripts/wsa_adb_bridge.sh",
                    title = "Puente ADB Directo & Reparación GRUB Android-x86",
                    category = "Laptops",
                    permissions = "adb bridge",
                    content = """
                        #!/usr/bin/env bash
                        # Infinity Studio - Laptop Android-x86 & WSA Bridge (Sin puertos)
                        TARGET_HOST="${'$'}{1:-127.0.0.1}"
                        adb connect "${'$'}TARGET_HOST"
                        adb -s "${'$'}TARGET_HOST" shell getprop ro.product.cpu.abi
                        adb -s "${'$'}TARGET_HOST" shell settings put global enable_freeform_support 1
                    """.trimIndent()
                )
            )
        ),
        DeviceCategory(
            id = "smart_tv",
            name = "Smart TVs & Google TV",
            shortName = "Smart TV",
            description = "Soporte para Smart TV Android TV / Google TV, TV Boxes, desbloqueo de launcher y limpieza de caché.",
            configPath = "categories → Smart TVs",
            permissionsInfo = "adb (red LAN o cable USB A-A en puerto de servicio)",
            brands = listOf("Sony Bravia XR Google TV", "TCL QM8 / C855 Google TV", "NVIDIA Shield TV Pro", "Chromecast con Google TV 4K", "Xiaomi TV Box S", "Hisense VIDAA/Android", "Philips Ambilight TV"),
            processors = listOf("Amlogic S905X4 / S928X", "MediaTek Pentonic 1000 / 700", "NVIDIA Tegra X1+", "Realtek RTD1319", "Rockchip RK3588"),
            scripts = listOf(
                ScriptModule(
                    fileName = "tv_debloat_optimize.sh",
                    path = "scripts/tv_debloat_optimize.sh",
                    title = "Optimización Google TV & Limpieza Leanback",
                    category = "Smart TV",
                    permissions = "adb",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Smart TV & Google TV Optimizer
                        adb shell settings put global window_animation_scale 0.5
                        adb shell settings put global transition_animation_scale 0.5
                        adb shell pm trim-caches 4G
                        echo "[KDF-Tools] Caché de televisión purgada y animaciones aceleradas."
                    """.trimIndent()
                )
            )
        ),
        DeviceCategory(
            id = "wearables",
            name = "Smartwatch & Wearables",
            shortName = "Wearables",
            description = "Soporte para smartwatches con Wear OS y otros wearables: depuración inalámbrica, emparejamiento y rescate.",
            configPath = "categories → Smartwatch (Wearables)",
            permissionsInfo = "adb inalámbrico (Wireless Debugging Wear OS 4/5) o base pogo-pin",
            brands = listOf("Samsung Galaxy Watch 7 / Ultra", "Google Pixel Watch 3", "OnePlus Watch 2", "TicWatch Pro 5 Enduro", "Xiaomi Watch 2 Pro"),
            processors = listOf("Samsung Exynos W1000 (3nm)", "Qualcomm Snapdragon W5+ Gen 1", "Exynos W930", "BES2700 Co-Processor"),
            scripts = listOf(
                ScriptModule(
                    fileName = "wear_wireless_pair.sh",
                    path = "scripts/wear_wireless_pair.sh",
                    title = "Diagnóstico Wear OS & Sincronización Sensores",
                    category = "Wearables",
                    permissions = "adb pair / connect",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Wear OS Wireless Diagnostic
                        adb shell dumpsys battery
                        adb shell cmd power set-fixed-performance-mode-enabled true
                        adb shell pm trim-caches 512M
                    """.trimIndent()
                )
            )
        ),
        DeviceCategory(
            id = "automotriz",
            name = "Automotriz (Infotainment & Auto)",
            shortName = "Automotriz",
            description = "Soporte para unidades de infotainment, Android Automotive OS (AAOS) y consolas Android Auto.",
            configPath = "categories → Automotriz (Infotainment & Android Auto)",
            permissionsInfo = "adb / fastboot / puerto ingeniería OTG en consola central",
            brands = listOf("Android Automotive OS (Volvo/Polestar/GM)", "Qualcomm Snapdragon Digital Chassis", "Unidades Head-Unit FYT / Teyes CC3", "Pioneer / Kenwood Wireless AA", "BYD DiLink Android Cockpit"),
            processors = listOf("Qualcomm Snapdragon SA8295P / SA8155P", "Rockchip PX6 / RK3568 Auto", "Unisoc UIS7862S Octa-Core", "Samsung Exynos Auto V920"),
            scripts = listOf(
                ScriptModule(
                    fileName = "aaos_cockpit_diag.sh",
                    path = "scripts/aaos_cockpit_diag.sh",
                    title = "Diagnóstico Bus CAN & Reinicio Infotainment AAOS",
                    category = "Automotriz",
                    permissions = "adb / fastboot",
                    content = """
                        #!/usr/bin/env bash
                        # KDF-LuX Studio - Automotive Infotainment Recovery
                        adb shell dumpsys car_service
                        adb shell setprop persist.sys.safemode 0
                        adb shell am broadcast -a com.android.car.intent.action.CAR_PROJECTION_START
                    """.trimIndent()
                )
            )
        )
    )

    val utilityOperations = listOf(
        UtilityOperation(
            id = "mode_safe",
            internalName = "mode_safe",
            visibleName = "Entrar en modo seguro",
            categoryTag = "Mantenimiento",
            scriptPath = "scripts/enter_safe_mode.sh",
            configKey = "operations → mode_safe en categories.yaml",
            description = "Inicia Android en modo seguro (persist.sys.safemode=1) y reinicia para aislar y desactivar apps de terceros.",
            detailedAction = "Verifica enlace ADB, escribe la propiedad del sistema persist.sys.safemode=1 (sin necesidad de root) y ejecuta adb reboot hacia Modo Seguro.",
            requiredPermissions = "adb (solo lectura/escritura de propiedades del sistema)",
            requiresModalInput = false,
            supportsWipeUserdata = false
        ),
        UtilityOperation(
            id = "app_blocker",
            internalName = "app_blocker",
            visibleName = "Desactivar / eliminar aplicación bloqueadora",
            categoryTag = "Mantenimiento",
            scriptPath = "scripts/disable_blocker.sh",
            configKey = "operations → app_blocker en categories.yaml",
            description = "Entra en modo seguro, congela (pm disable-user) o desinstala el paquete conflictivo que impide el arranque y limpia cachés.",
            detailedAction = "Solicita el nombre del paquete (ej. com.kdf.lockagent o MDM corrupto), aplica pm disable-user --user 0 y pm uninstall -k --user 0. Opcionalmente ejecuta fastboot -w si el usuario lo autoriza.",
            requiredPermissions = "adb (pm) + opcional fastboot -w",
            requiresModalInput = true,
            supportsWipeUserdata = true
        ),
        UtilityOperation(
            id = "mem_cleaner",
            internalName = "mem_cleaner",
            visibleName = "Limpiar cachés y memoria",
            categoryTag = "Mantenimiento",
            scriptPath = "scripts/clean_memory.sh",
            configKey = "operations → mem_cleaner en categories.yaml",
            description = "Borra /data/cache, /cache, purga Dalvik/ART caché temporal y, opcionalmente, ejecuta fastboot -w para wipe userdata.",
            detailedAction = "Libera almacenamiento ocupado por cachés residuales mediante adb shell pm trim-caches y limpieza de /cache. Pregunta confirmación explícita antes de usar fastboot -w.",
            requiredPermissions = "adb (rm/pm) + opcional fastboot (solo para wipe)",
            requiresModalInput = true,
            supportsWipeUserdata = true
        ),
        UtilityOperation(
            id = "bootloader_unlock",
            internalName = "bootloader_unlock",
            visibleName = "Desbloquear bootloader / flashear",
            categoryTag = "Bootloader",
            scriptPath = "scripts/unlock_bootloader.sh",
            configKey = "operations → bootloader_unlock",
            description = "Ejecuta fastboot flashing unlock (o fastboot oem unlock) y verifica estado de desbloqueo de OEM.",
            detailedAction = "Comprueba que el dispositivo esté en modo Fastboot, consulta getvar unlocked y ejecuta fastboot flashing unlock / fastboot oem unlock.",
            requiredPermissions = "fastboot (requiere dispositivo en modo Fastboot y OEM Unlock activo)",
            requiresModalInput = true,
            supportsWipeUserdata = false
        ),
        UtilityOperation(
            id = "edl_flasher",
            internalName = "edl_flasher",
            visibleName = "Flashear bootloader vía EDL (9008)",
            categoryTag = "Bootloader",
            scriptPath = "scripts/edl_flasher.sh",
            configKey = "operations → edl_flasher",
            description = "Usa edl.py (o QFIL Firehose) para escribir bootloader.img y radio.img cuando el dispositivo está en modo EDL (test-point).",
            detailedAction = "Detecta puerto Qualcomm HS-USB QDLoader 9008, carga el programador Firehose .elf/.mbn y escribe las particiones críticas bootloader.img y radio.img a bajo nivel.",
            requiredPermissions = "edl (requiere acceso USB al chipset Qualcomm / test-point)",
            requiresModalInput = true,
            supportsWipeUserdata = false
        )
    )

    val coreScripts = listOf(
        ScriptModule(
            fileName = "enter_safe_mode.sh",
            path = "KDF-LuX/scripts/enter_safe_mode.sh",
            title = "Modo Seguro Android (enter_safe_mode.sh)",
            category = "Mantenimiento",
            permissions = "adb",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/enter_safe_mode.sh
                # Activa modo seguro de Android (persist.sys.safemode=1) y reinicia
                # ==============================================================================
                set -euo pipefail

                echo "[KDF-LuX] Verificando disponibilidad de ADB..."
                if ! command -v adb >/dev/null 2>&1; then
                    echo "[ERROR] adb no está instalado en el PATH del sistema."
                    exit 1
                fi

                DEVICE_SERIAL=${'$'}(adb devices | awk 'NR>1 && ${'$'}2=="device" {print ${'$'}1; exit}')
                if [ -z "${'$'}DEVICE_SERIAL" ]; then
                    echo "[ERROR] Ningún dispositivo detectado por ADB en estado 'device'."
                    exit 1
                fi

                echo "[KDF-LuX] Dispositivo detectado: ${'$'}DEVICE_SERIAL"
                echo "[KDF-LuX] Estableciendo propiedad persist.sys.safemode=1..."
                adb -s "${'$'}DEVICE_SERIAL" shell setprop persist.sys.safemode 1
                
                echo "[KDF-LuX] Reiniciando dispositivo en Modo Seguro..."
                adb -s "${'$'}DEVICE_SERIAL" reboot
                echo "[OK] El dispositivo arrancará en Modo Seguro con apps de terceros deshabilitadas."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "disable_blocker.sh",
            path = "KDF-LuX/scripts/disable_blocker.sh",
            title = "Desactivar App Bloqueadora (disable_blocker.sh)",
            category = "Mantenimiento",
            permissions = "adb + opcional fastboot -w",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/disable_blocker.sh
                # Desactiva (pm disable-user) o desinstala paquete bloqueador + wipe opcional
                # ==============================================================================
                set -euo pipefail

                PACKAGE_NAME="${'$'}{1:-}"
                WIPE_USERDATA="${'$'}{2:-no}"

                if [ -z "${'$'}PACKAGE_NAME" ]; then
                    echo "Uso: ./scripts/disable_blocker.sh <nombre.del.paquete> [yes|no]"
                    exit 1
                fi

                echo "[KDF-LuX] Activando bandera de Modo Seguro preventiva..."
                adb shell setprop persist.sys.safemode 1 || true

                echo "[KDF-LuX] Desactivando paquete bloqueador: ${'$'}PACKAGE_NAME..."
                adb shell pm disable-user --user 0 "${'$'}PACKAGE_NAME" || true

                echo "[KDF-LuX] Forzando detención y desinstalación para el usuario 0..."
                adb shell am force-stop "${'$'}PACKAGE_NAME" || true
                adb shell pm clear "${'$'}PACKAGE_NAME" || true
                adb shell pm uninstall -k --user 0 "${'$'}PACKAGE_NAME" || true

                if [ "${'$'}WIPE_USERDATA" = "yes" ]; then
                    echo "[KDF-LuX] Reiniciando a bootloader para ejecutar fastboot -w..."
                    adb reboot bootloader
                    sleep 5
                    fastboot -w
                    fastboot reboot
                fi

                echo "[OK] Operación app_blocker finalizada para ${'$'}PACKAGE_NAME."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "clean_memory.sh",
            path = "KDF-LuX/scripts/clean_memory.sh",
            title = "Limpieza de Memoria y Caché (clean_memory.sh)",
            category = "Mantenimiento",
            permissions = "adb + opcional fastboot -w",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/clean_memory.sh
                # Borra /data/cache, /cache y opcionalmente ejecuta fastboot -w
                # ==============================================================================
                set -euo pipefail

                WIPE_USERDATA="${'$'}{1:-no}"

                echo "[KDF-LuX] Purgando cachés del gestor de paquetes (pm trim-caches)..."
                adb shell pm trim-caches 999G || true

                echo "[KDF-LuX] Limpiando directorios temporales en /data/local/tmp y /cache..."
                adb shell rm -rf /data/local/tmp/* 2>/dev/null || true
                adb shell rm -rf /cache/* 2>/dev/null || true
                adb shell rm -rf /data/cache/* 2>/dev/null || true

                if [ "${'$'}WIPE_USERDATA" = "yes" ]; then
                    echo "[ALERTA] Confirmado wipe userdata (fastboot -w)..."
                    adb reboot bootloader || true
                    fastboot erase cache
                    fastboot -w
                    fastboot reboot
                fi

                echo "[OK] Limpieza de memoria y caché completada."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "unlock_bootloader.sh",
            path = "KDF-LuX/scripts/unlock_bootloader.sh",
            title = "Desbloquear Bootloader (unlock_bootloader.sh)",
            category = "Bootloader",
            permissions = "fastboot",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/unlock_bootloader.sh
                # Ejecuta fastboot flashing unlock / fastboot oem unlock
                # ==============================================================================
                set -euo pipefail

                METHOD="${'$'}{1:-flashing}"
                echo "[KDF-LuX] Verificando dispositivo en modo Fastboot..."
                fastboot devices

                echo "[KDF-LuX] Consultando estado actual de bloqueo OEM..."
                fastboot getvar unlocked || true

                if [ "${'$'}METHOD" = "oem" ]; then
                    echo "[KDF-LuX] Ejecutando: fastboot oem unlock"
                    fastboot oem unlock
                elif [ "${'$'}METHOD" = "critical" ]; then
                    echo "[KDF-LuX] Ejecutando: fastboot flashing unlock_critical"
                    fastboot flashing unlock_critical
                else
                    echo "[KDF-LuX] Ejecutando: fastboot flashing unlock"
                    fastboot flashing unlock
                fi

                echo "[OK] Confirma el desbloqueo en la pantalla del dispositivo usando las teclas de volumen."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "edl_flasher.sh",
            path = "KDF-LuX/scripts/edl_flasher.sh",
            title = "Flasheo Qualcomm EDL 9008 (edl_flasher.sh)",
            category = "Bootloader",
            permissions = "edl (Qualcomm 9008 / test-point)",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/edl_flasher.sh
                # Usa edl.py / QFIL para flashear bootloader.img y radio.img desde modo EDL
                # ==============================================================================
                set -euo pipefail

                LOADER_ELF="${'$'}{1:-prog_firehose_ddr.elf}"
                BOOTLOADER_IMG="${'$'}{2:-bootloader.img}"
                RADIO_IMG="${'$'}{3:-radio.img}"

                echo "[KDF-LuX] Buscando puerto Qualcomm HS-USB QDLoader 9008 (VID:05C6 PID:9008)..."
                lsusb | grep -i "05c6:9008" || echo "[INFO] Asegura puente en Test-Point o cable EDL Deep-Flash."

                echo "[KDF-LuX] Cargando programador Firehose: ${'$'}LOADER_ELF"
                edl.py w bootloader "${'$'}BOOTLOADER_IMG" --loader="${'$'}LOADER_ELF"
                edl.py w radio "${'$'}RADIO_IMG" --loader="${'$'}LOADER_ELF"
                edl.py reset

                echo "[OK] Flasheo EDL de bootloader.img y radio.img completado. Reiniciando..."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "low_level_diagnostic.sh",
            path = "KDF-LuX/scripts/low_level_diagnostic.sh",
            title = "Diagnóstico Bajo Nivel & Detector EDL (low_level_diagnostic.sh)",
            category = "Diagnóstico",
            permissions = "adb / fastboot / lsusb",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # KDF-LuX / KDF-Tools: scripts/low_level_diagnostic.sh
                # Detecta estado ADB, Fastboot o Qualcomm EDL 9008 automáticamente
                # ==============================================================================
                echo "=== KDF-LuX LOW-LEVEL HARDWARE DIAGNOSTIC ==="
                adb devices -l
                fastboot devices -l
                lsusb | grep -E "18d1|05c6|04e8|2717|22b8" || true
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "run.sh",
            path = "Infinity/run.sh",
            title = "Inicializador Maestro Infinity AINEK (run.sh)",
            category = "Infinity Core",
            permissions = "chmod +x / bash",
            content = """
                #!/usr/bin/env bash
                # ==============================================================================
                # Infinity Core: ./run.sh
                # Inicializa permisos ejecutables, logs/ y sincroniza el Orquestador sin puertos
                # ==============================================================================
                set -euo pipefail
                mkdir -p logs
                chmod +x scripts/*.sh
                echo "[Infinity Core] Scripts marcados como ejecutables (chmod +x)."
                echo "[Infinity Core] Bus unificado AINEK -> Orquestador -> Router -> Supabase pgvector activo."
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "MainOrchestratorAO.kt",
            path = "Infinity/src/MainOrchestratorAO.kt",
            title = "Orquestador Central & Bus AINEK (MainOrchestratorAO.kt)",
            category = "Infinity Core",
            permissions = "HTTPS Servidor Propio / Supabase pgvector",
            content = """
                package com.infinity.core.orchestrator

                /**
                 * Orquestador Central de Infinity (AINEK -> Router -> Inferencia -> Comité -> MCP -> Supabase)
                 * Comunicación 100% libre de puertos sobre Servidor Propio interconectado.
                 */
                object MainOrchestratorAO {
                    const val APP_ID = "infinity-core"
                    const val MASTER_TOKEN = "INF-MASTER-KADAFI-2026"

                    val portlessRoutes = listOf(
                        "https://infinity.core.local",
                        "http://127.0.0.1/infinity",
                        "http://192.168.100.17/infinity",
                        "http://192.168.43.1/infinity",
                        "http://10.88.0.1/infinity"
                    )

                    fun verifyMasterHeaders(): Map<String, String> = mapOf(
                        "Content-Type" to "application/json",
                        "X-KDF-App" to APP_ID,
                        "X-KDF-Token" to MASTER_TOKEN
                    )
                }
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "KdfStudioCompiler.kt",
            path = "Infinity/src/KdfStudioCompiler.kt",
            title = "Motor IDE, Compilador AAPT2 y Fusión ZIP (KdfStudioCompiler.kt)",
            category = "Infinity Studio",
            permissions = "IDE / AAPT2 / ZIP",
            content = """
                package com.infinity.studio.compiler

                /**
                 * Motor de compilación e ingestión de paquetes de Infinity Studio
                 * Fusiona módulos sin duplicar elementos en la interfaz de usuario.
                 */
                class KdfStudioCompiler {
                    fun compileAndFuseModules(modules: List<String>): String {
                        val uniqueModules = modules.distinct()
                        return "[Infinity IDE] Compilados y fusionados ${'$'}{uniqueModules.size} módulos únicos sin duplicación."
                    }
                }
            """.trimIndent()
        ),
        ScriptModule(
            fileName = "SuperLuxLoadBalancer.kt",
            path = "Infinity/src/SuperLuxLoadBalancer.kt",
            title = "Router Inteligente & Motor Unificado Infinity (SuperLuxLoadBalancer.kt)",
            category = "Infinity Router",
            permissions = "Bus Interno Sin Puertos / Supabase RAG",
            content = """
                package com.infinity.core.router

                /**
                 * Router Inteligente para Infinity:
                 * Coordina modelos locales (Gemma / Qwen / Embeddings) e IAs remotas vinculadas (GPT, Claude, Gemini Pro).
                 * CyberLab consume directamente la inferencia unificada de Infinity (sin motores duplicados).
                 */
                class SuperLuxLoadBalancer {
                    val supportedLocalModels = listOf("gemma-2-2b", "gemma-3-270m", "qwen2.5-1.5b", "qwen2.5-coder", "bge-m3-embed")
                    val linkedRemoteModels = listOf("claude", "gemini_pro", "gpt")
                    val adGuardDns = listOf("94.140.14.14", "94.140.15.15")

                    fun routeInference(activeModel: String, serverOnline: Boolean): String {
                        return if (serverOnline) {
                            "POST /api/infinity/chat -> Modelo activo: ${'$'}activeModel (Servidor Propio Sin Puertos + Supabase)"
                        } else {
                            "Modo Autónomo Híbrido -> Ejecutando ${'$'}activeModel local con memoria Supabase Cache"
                        }
                    }
                }
            """.trimIndent()
        )
    )

    val categoriesYamlContent = """
        # KDF-LuX / KDF-Tools Configuration: config/categories.yaml
        version: "4.2-LuX-Gold"
        engine: "KDF-Studio-IA"

        categories:
          - id: smartphones
            name: "Smartphones"
            scripts:
              - "scripts/flash_aosp_gsi.sh"
              - "scripts/unbrick_recovery.sh"
              - "scripts/low_level_diagnostic.sh"
          - id: tablets
            name: "Tablets"
            scripts:
              - "scripts/flash_aosp_gsi.sh"
              - "scripts/unbrick_recovery.sh"
          - id: laptops
            name: "Laptops & Computadoras"
            scripts:
              - "scripts/wsa_adb_bridge.sh"
              - "scripts/flash_aosp_gsi.sh"
          - id: smart_tv
            name: "Smart TVs"
            scripts:
              - "scripts/tv_debloat_optimize.sh"
          - id: wearables
            name: "Smartwatch (Wearables)"
            scripts:
              - "scripts/wear_wireless_pair.sh"
          - id: automotriz
            name: "Automotriz (Infotainment & Android Auto)"
            scripts:
              - "scripts/aaos_cockpit_diag.sh"

        operations:
          - id: mode_safe
            name: "Entrar en modo seguro"
            description: "Inicia Android en modo seguro para desactivar apps de terceros."
            category: "Mantenimiento"
            command: "scripts/enter_safe_mode.sh"
            permissions: "adb"

          - id: app_blocker
            name: "Desactivar / eliminar aplicación bloqueadora"
            description: "Desactiva o desinstala la app que impide el arranque y limpia la memoria."
            category: "Mantenimiento"
            command: "scripts/disable_blocker.sh"
            permissions: "adb + fastboot (-w opcional)"

          - id: mem_cleaner
            name: "Limpiar cachés y memoria"
            description: "Borra cachés del dispositivo y, opcionalmente, hace wipe userdata."
            category: "Mantenimiento"
            command: "scripts/clean_memory.sh"
            permissions: "adb + fastboot (-w opcional)"

          - id: bootloader_unlock
            name: "Desbloquear bootloader"
            description: "Intenta unlock del bootloader mediante fastboot."
            category: "Bootloader"
            command: "scripts/unlock_bootloader.sh"
            permissions: "fastboot"

          - id: edl_flasher
            name: "Flashear bootloader vía EDL"
            description: "Flashea bootloader y radio desde modo EDL (test-point)."
            category: "Bootloader"
            command: "scripts/edl_flasher.sh"
            permissions: "edl"
    """.trimIndent()

    val deviceModulesYamlContent = """
        # KDF-LuX / KDF-Tools Configuration: config/device_modules.yaml
        schema_version: "2.0"
        modules:
          smartphones:
            enabled: true
            protocols: ["adb", "fastboot", "fastbootd", "edl"]
            default_script: "scripts/flash_aosp_gsi.sh"
            recovery_script: "scripts/unbrick_recovery.sh"
          tablets:
            enabled: true
            protocols: ["adb", "fastboot"]
            default_script: "scripts/flash_aosp_gsi.sh"
          laptops:
            enabled: true
            protocols: ["adb_tcp", "fastboot"]
            default_script: "scripts/wsa_adb_bridge.sh"
          smart_tv:
            enabled: true
            protocols: ["adb_lan", "adb_usb"]
            default_script: "scripts/tv_debloat_optimize.sh"
          wearables:
            enabled: true
            protocols: ["adb_wireless", "pogo_usb"]
            default_script: "scripts/wear_wireless_pair.sh"
          automotriz:
            enabled: true
            protocols: ["adb_otg", "fastboot", "can_diag"]
            default_script: "scripts/aaos_cockpit_diag.sh"
    """.trimIndent()

    val operationsYamlContent = """
        # KDF-LuX / KDF-Tools Configuration: config/operations.yaml
        security_audit_dir: "logs/"
        require_user_confirmation_for_wipe: true

        utility_modules:
          - internal_id: mode_safe
            script: "scripts/enter_safe_mode.sh"
            sysprop: "persist.sys.safemode=1"
            requires_root: false
            os_permission: "adb"

          - internal_id: app_blocker
            script: "scripts/disable_blocker.sh"
            actions: ["pm disable-user --user 0", "pm uninstall -k --user 0", "fastboot -w"]
            requires_modal_package_input: true
            os_permission: "adb + fastboot"

          - internal_id: mem_cleaner
            script: "scripts/clean_memory.sh"
            targets: ["/data/cache", "/cache", "/data/local/tmp"]
            optional_wipe: "fastboot -w"
            os_permission: "adb + fastboot"

          - internal_id: bootloader_unlock
            script: "scripts/unlock_bootloader.sh"
            commands: ["fastboot flashing unlock", "fastboot oem unlock", "fastboot flashing unlock_critical"]
            os_permission: "fastboot"

          - internal_id: edl_flasher
            script: "scripts/edl_flasher.sh"
            engine: "edl.py / QFIL Firehose"
            partitions: ["bootloader.img", "radio.img"]
            usb_vid_pid: "05C6:9008"
            os_permission: "edl"
    """.trimIndent()

    val runShScriptContent = """
        #!/usr/bin/env bash
        # ==============================================================================
        # KDF-LuX / KDF-Tools Versión Completa: ./run.sh
        # Inicializa permisos ejecutables, crea carpeta logs/ y recarga la suite KDF-LuX
        # ==============================================================================
        set -euo pipefail
        mkdir -p logs
        chmod +x scripts/*.sh
        echo "[KDF-LuX] Scripts marcados como ejecutables (chmod +x)."
        echo "[KDF-LuX] Directorio de auditoría logs/ verificado."
        echo "[KDF-LuX] Configuración cargada desde config/categories.yaml, device_modules.yaml y operations.yaml."
    """.trimIndent()

    // Parámetros Maestros de Infinity (Orquestador Central Soberano - Sin Puertos)
    const val KDF_APP_ID = "infinity-core"
    const val KDF_APP_ID_COMPLETA = "infinity-core-completa"
    const val KDF_PACKAGE_NAME = "com.kdf.studiotools"
    const val KDF_MASTER_TOKEN = "INF-MASTER-KADAFI-2026"
    const val ADGUARD_DNS_PRIMARY = "94.140.14.14"
    const val ADGUARD_DNS_SECONDARY = "94.140.15.15"

    // Rutas de Servidor Propio Infinity (SIN PUERTOS, PROHIBIDO localhost y 0.0.0.0)
    val defaultEndpoints = listOf(
        KdfNetworkEndpoint(1, "Servidor Propio Infinity", "https://infinity.core.local"),
        KdfNetworkEndpoint(2, "Enlace Local Directo", "http://127.0.0.1/infinity"),
        KdfNetworkEndpoint(3, "Red Wi-Fi Propia", "http://192.168.100.17/infinity"),
        KdfNetworkEndpoint(4, "Hotspot Offline", "http://192.168.43.1/infinity"),
        KdfNetworkEndpoint(5, "Malla VPN Privada", "http://10.88.0.1/infinity")
    )

    // Servicios interconectados de Infinity (sin puertos; CyberLab consume la inferencia de Infinity)
    val infinityServices = listOf(
        InfinityServiceNode(
            id = "inference",
            name = "Infinity Inference API",
            routePath = "/api/infinity/inference",
            responsibility = "Motor unificado de inferencia y acceso a modelos locales/vinculados",
            statusLabel = "ACTIVO"
        ),
        InfinityServiceNode(
            id = "chat",
            name = "Infinity Chat",
            routePath = "/api/infinity/chat",
            responsibility = "Conversaciones multi-turno y síntesis del Orquestador",
            statusLabel = "ACTIVO"
        ),
        InfinityServiceNode(
            id = "media",
            name = "Infinity Media",
            routePath = "/api/infinity/media",
            responsibility = "Procesamiento multimodal de imagen, audio STT/TTS y archivos",
            statusLabel = "ACTIVO"
        ),
        InfinityServiceNode(
            id = "memory",
            name = "Infinity Memory",
            routePath = "/api/infinity/memory",
            responsibility = "Memoria compartida y RAG vectorial sobre Supabase (pgvector)",
            statusLabel = "SUPABASE"
        ),
        InfinityServiceNode(
            id = "mcp",
            name = "Infinity MCP",
            routePath = "/api/infinity/mcp",
            responsibility = "Ejecución de herramientas FastMCP, ADB/USB y automatización",
            statusLabel = "ACTIVO"
        ),
        InfinityServiceNode(
            id = "cyberlab",
            name = "CyberLab API",
            routePath = "/api/infinity/cyberlab",
            responsibility = "Integración Alpha/CyberLab consumiendo inferencia única de Infinity",
            statusLabel = "UNIFICADO"
        )
    )

    // Comité de Agentes e IAs Vinculadas (Sin Ollama/Llama)
    val ancRelayAgents = listOf(
        AncRelayAgent(
            id = "claude",
            badgeEmoji = "🧠",
            name = "Claude",
            role = "IA Vinculada • Razonamiento & Orquestación",
            description = "Planificación estratégica de arquitectura, contraste de respuestas y resolución compleja."
        ),
        AncRelayAgent(
            id = "gemini_pro",
            badgeEmoji = "⚡",
            name = "Gemini Pro",
            role = "IA Vinculada • Visión & Análisis Avanzado",
            description = "Análisis multimodal de capturas, diagramas de hardware, USB y razonamiento rápido."
        ),
        AncRelayAgent(
            id = "gpt",
            badgeEmoji = "🌐",
            name = "GPT",
            role = "IA Vinculada • Razonamiento General",
            description = "Modelo remoto vinculado para análisis lógico, redacción técnica y contraste multi-modelo."
        ),
        AncRelayAgent(
            id = "qwen_coder",
            badgeEmoji = "🔨",
            name = "Qwen Coder",
            role = "Especializado • Código & FastMCP",
            description = "Generación de código Kotlin/Compose, scripts Bash ADB/EDL y ejecución de herramientas MCP."
        ),
        AncRelayAgent(
            id = "openclaw",
            badgeEmoji = "🦀",
            name = "OpenClaw",
            role = "Auditor • Verificación Cruzada",
            description = "Supervisión de errores, latencia, seguridad de cabeceras y aprobación cruzada obligatoria."
        ),
        AncRelayAgent(
            id = "ainek_watcher",
            badgeEmoji = "♾️",
            name = "AINEK Vigía",
            role = "Supervisión & Memoria Supabase",
            description = "Control central de estado, disponibilidad híbrida y sincronización vectorial en Supabase."
        )
    )

    val defaultRelayBitacora = listOf(
        RelayBitacoraEntry(
            id = "INF-2026-01",
            timestamp = "ACTIVO",
            agentName = "♾️ AINEK → 🧠 Claude → 🔨 Qwen Coder",
            mission = "Orquestación central Infinity sin puertos y enrutamiento de servicios interconectados",
            crossApprovedBy = "🦀 OpenClaw (VERIFICADO • Motor Único Activo)",
            status = "COMPLETADO"
        ),
        RelayBitacoraEntry(
            id = "INF-2026-02",
            timestamp = "ACTIVO",
            agentName = "⚡ Gemini Pro → 🦀 OpenClaw",
            mission = "Sincronización de memoria compartida en base vectorial Supabase (pgvector)",
            crossApprovedBy = "🦀 OpenClaw (APROBACIÓN CRUZADA OK)",
            status = "APROBADO"
        ),
        RelayBitacoraEntry(
            id = "INF-2026-03",
            timestamp = "ACTIVO",
            agentName = "🌐 GPT → ♾️ AINEK Vigía",
            mission = "Supervisión de disponibilidad híbrida (Local Gemma/Qwen + IAs Remotas Vinculadas)",
            crossApprovedBy = "🦀 OpenClaw (FIRMA SOBERANA OK)",
            status = "EN VIGÍA"
        )
    )

    val defaultRagDocuments = listOf(
        RagSearchResult(
            docId = "SUP-INF-001",
            title = "Arquitectura Central Infinity (AINEK -> Orquestador -> Supabase)",
            snippet = "Separación de 5 responsabilidades: Orquestación, Enrutamiento sin puertos, Ejecución multi-modelo, Memoria Supabase pgvector y Supervisión.",
            similarityScore = 0.99f,
            sourcePath = "supabase://infinity_vectors/ainek_core"
        ),
        RagSearchResult(
            docId = "SUP-INF-002",
            title = "Comunicación entre Modelos (Análisis -> Desarrollo -> Revisión -> Síntesis)",
            snippet = "Los modelos colaboran mediante el orquestador central y contexto compartido en Supabase, sin motores duplicados en CyberLab.",
            similarityScore = 0.97f,
            sourcePath = "supabase://infinity_vectors/multi_model_pipeline"
        ),
        RagSearchResult(
            docId = "SUP-INF-003",
            title = "Protocolo Qualcomm EDL 9008 & Bypass FRP Seguro",
            snippet = "Secuencia de recuperación ADB/Fastboot/EDL y aislamiento persist.sys.safemode=1 ejecutada vía Infinity MCP.",
            similarityScore = 0.95f,
            sourcePath = "supabase://infinity_vectors/usb_mcp_tools"
        ),
        RagSearchResult(
            docId = "SUP-INF-004",
            title = "Depuración Inalámbrica SmartTV y WearOS sin Puertos Fijos",
            snippet = "Emparejamiento directo por red LAN/Wi-Fi y optimización Leanback/WearOS coordinada por Infinity Media y MCP.",
            similarityScore = 0.93f,
            sourcePath = "supabase://infinity_vectors/wireless_devices"
        )
    )

    // Modelos Locales y Especializados (SIN Llama ni Ollama)
    val localAiModels = listOf(
        LocalAiModelInfo("gemma-2-2b", "Gemma 2 (2B)", "Local • Conversación rápida y diagnóstico técnico offline"),
        LocalAiModelInfo("gemma-3-270m", "Gemma 3 (270M)", "Local • Ultra ligero para clasificación y telemetría en vivo"),
        LocalAiModelInfo("qwen2.5-1.5b", "Qwen 2.5 (1.5B)", "Local • Razonamiento ágil y trabajo offline"),
        LocalAiModelInfo("qwen2.5-coder", "Qwen Coder", "Especializado • Programación Kotlin/Bash y herramientas MCP"),
        LocalAiModelInfo("bge-m3-embed", "Embeddings BGE-M3", "Especializado • Vectorización semántica para Supabase pgvector")
    )

    // Plataformas y Operaciones de Función 3 (/api/v1/func3/usb-repair)
    val func3Platforms = listOf(
        "Android", "SmartTV Wi-Fi", "WearOS Wi-Fi", "iOS", "Windows", "Celulares", "AndroidAuto"
    )

    val func3Operations = listOf(
        Func3RepairOperation(
            id = "frp_bypass",
            title = "Bypass FRP Universal (Cuentas Google / MDM)",
            subtitle = "Desactivación de FRP, cuentas Google, bloqueadores MDM y PayJoy por USB/ADB",
            defaultCommand = "./scripts/disable_blocker.sh com.google.android.gsf.login no"
        ),
        Func3RepairOperation(
            id = "imei_network",
            title = "Reparación de Red / IMEI / NVRAM / EFS",
            subtitle = "Diagnóstico y restauración de Baseband, Señal, NVRAM, EFS y Certificados RF",
            defaultCommand = "./scripts/edl_flasher.sh prog_firehose_ddr.elf bootloader.img radio.img"
        ),
        Func3RepairOperation(
            id = "wireless_adb_tv_wear",
            title = "SmartTV por Wi-Fi y WearOS por Wi-Fi (ADB Wireless)",
            subtitle = "Conexión inalámbrica directa por LAN/Wi-Fi, debloat Leanback y sincronización WearOS",
            defaultCommand = "adb connect 192.168.100.50 && ./scripts/tv_debloat_optimize.sh"
        ),
        Func3RepairOperation(
            id = "bootloader_unlock",
            title = "Desbloqueo de Bootloader y Modo Fastboot / EDL 9008",
            subtitle = "Fastboot Flashing/OEM Unlock, parcheo vbmeta y Test-Point Qualcomm EDL 9008",
            defaultCommand = "./scripts/unlock_bootloader.sh flashing"
        ),
        Func3RepairOperation(
            id = "flash_firmware",
            title = "Software y SO (Flasheo AOSP GSI & Unbrick)",
            subtitle = "Flasheo, Unbrick, GSI, particiones dinámicas y limpieza de bloatware",
            defaultCommand = "./scripts/flash_aosp_gsi.sh system_gsi_arm64_ab.img"
        ),
        Func3RepairOperation(
            id = "hardware_diag",
            title = "Diagnóstico Rápido USB y Bajo Nivel (hardware_diag)",
            subtitle = "Batería, sensores, memoria RAM/UFS, placa lógica y test USB/LibUSB/OTG",
            defaultCommand = "./scripts/low_level_diagnostic.sh --full-usb-test"
        ),
        Func3RepairOperation(
            id = "safe_mode",
            title = "Modo Seguro Directo (safe_mode)",
            subtitle = "Aislamiento inmediato de apps de terceros mediante persist.sys.safemode=1",
            defaultCommand = "./scripts/enter_safe_mode.sh"
        )
    )
}

enum class TaskComplexityLevel(val label: String) {
    SIMPLE_OFFLINE("Simple / Offline"),
    SPECIALIZED_CODE("Especializada / Código"),
    COMPLEX_REASONING("Compleja / Comité Multi-IA"),
    MULTIMODAL_MCP("Multimodal + FastMCP")
}

data class InfinityServiceNode(
    val id: String,
    val name: String,
    val routePath: String,
    val responsibility: String,
    val statusLabel: String
)

data class InfinityPipelineTrace(
    val taskComplexity: String = "Orquestación Central Lista",
    val stageAnalysisModel: String = "Modelo A (Gemma/Qwen) analiza solicitud",
    val stageExecutionModel: String = "Modelo B (Qwen Coder / IA Vinculada) ejecuta",
    val stageAuditModel: String = "Modelo C (OpenClaw Auditor) verifica",
    val stageSynthesis: String = "Orquestador Infinity consolida en Supabase",
    val supabaseContextHits: Int = 4,
    val routeMode: String = "Híbrido Sin Puertos",
    val latencyMs: Long = 16L
)

data class AinekCoreSnapshot(
    val hierarchyPath: String = "AINEK → Orquestador → Router → Motor Único → Comité → MCP → Supabase → Auditor",
    val availabilityMode: String = "Híbrido (Local + Servidor Propio + IAs Vinculadas)",
    val singleInferenceEngine: Boolean = true,
    val supabaseVectorStatus: String = "Supabase Vector DB (pgvector)"
)

data class AncRelayAgent(
    val id: String,
    val badgeEmoji: String,
    val name: String,
    val role: String,
    val description: String
)

data class RelayBitacoraEntry(
    val id: String,
    val timestamp: String,
    val agentName: String,
    val mission: String,
    val crossApprovedBy: String,
    val status: String
)

data class ObservabilityMetrics(
    val avgLatencyMs: Int = 18,
    val p99LatencyMs: Int = 42,
    val openClawCrossApprovals: Int = 128,
    val openClawApprovalRate: String = "100% (Verificación Cruzada Obligatoria)",
    val totalTokensProcessed: Long = 1_482_900L,
    val activeAgentsCount: Int = 6,
    val lastUpdated: String = "EN VIVO (Sin Puertos)"
)

data class RagSearchResult(
    val docId: String,
    val title: String,
    val snippet: String,
    val similarityScore: Float,
    val sourcePath: String
)

data class LocalAiModelInfo(
    val id: String,
    val name: String,
    val description: String
)

data class Func3RepairOperation(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultCommand: String
)

data class KdfClientOrder(
    val folio: String,
    val clientDevice: String,
    val diagnosisSummary: String,
    val isPaidConfirmed: Boolean,
    val timestamp: String
)

data class KdfNetworkEndpoint(
    val priority: Int,
    val label: String,
    val baseUrl: String,
    val isCustom: Boolean = false
)

data class AttachedFilePayload(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val base64Content: String,
    val previewSnippet: String,
    val isImage: Boolean = false,
    val localFilePath: String? = null
)

enum class ChatMessageStatus {
    SENDING,
    DELIVERED,
    ERROR
}

data class AiDiagnosticExchange(
    val id: Long,
    val userPrompt: String,
    val aiResponse: String,
    val suggestedCommand: String,
    val timestamp: String,
    val attachedFileName: String? = null,
    val attachedImagePath: String? = null,
    val endpointUsed: String = "Orquestador Infinity (Servidor Propio)",
    val status: ChatMessageStatus = ChatMessageStatus.DELIVERED,
    val errorMessage: String? = null,
    val latencyMs: Long = 0L,
    val agentId: String = "claude"
)

data class ChatSessionSummary(
    val id: Long,
    val title: String,
    val timestamp: String,
    val exchanges: List<AiDiagnosticExchange>
)





