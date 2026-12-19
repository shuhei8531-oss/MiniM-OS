# MiniM OS 1.0.1
MINIM_PATH := vendor/minim

PRODUCT_PACKAGES += MiniMWeather

# 着信音・通知音・シャッター音
PRODUCT_COPY_FILES += \
    $(call find-copy-subdir-files,*.ogg,$(MINIM_PATH)/audio/ringtones,$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones) \
    $(call find-copy-subdir-files,*.ogg,$(MINIM_PATH)/audio/notifications,$(TARGET_COPY_OUT_PRODUCT)/media/audio/notifications) \
    $(MINIM_PATH)/audio/ui/camera_click.ogg:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ui/camera_click.ogg

# 壁紙（ロック画面用とライトモード用もストレージに入れておく）
PRODUCT_COPY_FILES += \
    $(call find-copy-subdir-files,*.png,$(MINIM_PATH)/wallpapers,$(TARGET_COPY_OUT_PRODUCT)/media/wallpaper)

# 既定の着信音・通知音（Lineageの設定より先に読ませる）
PRODUCT_PRODUCT_PROPERTIES += \
    ro.config.ringtone=MiniM_Phone.ogg \
    ro.config.notification_sound=MiniM_Notify2.ogg \
    ro.minim.version=1.3.2

# 既定の壁紙（ホーム：Black Waves）
DEVICE_PACKAGE_OVERLAYS += $(MINIM_PATH)/overlay

# MiniM OS 1.2: bundled Google apps (installed once on first boot as normal apps)
PRODUCT_PACKAGES += MiniMSetup
# MINIM_PUBLIC PRODUCT_COPY_FILES += $(call find-copy-subdir-files,*.apkx,vendor/minim/prebuilt/minim-apps,$(TARGET_COPY_OUT_PRODUCT)/etc/minim-apps)

# MiniM OS 1.3: MiniM Bar (edge panel, earbud effect, dark/light switch animation)
PRODUCT_PACKAGES += MiniMBar privapp-permissions-org.minim.bar.xml default-permissions-org.minim.bar.xml
