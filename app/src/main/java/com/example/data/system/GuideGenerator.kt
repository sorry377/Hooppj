package com.example.data.system

import com.example.model.DeviceTelemetry
import com.example.model.GuideStep
import com.example.model.RootMethod

object GuideGenerator {

  fun buildGuideForDevice(telemetry: DeviceTelemetry, method: RootMethod): List<GuideStep> {
    val targetImage = if (telemetry.requiresInitBoot) "init_boot.img" else "boot.img"
    val slotNote =
      if (telemetry.slotSuffix.startsWith("_")) {
        "อุปกรณ์ของคุณใช้ระบบ A/B Partition (Active Slot: ${telemetry.slotSuffix})"
      } else {
        "อุปกรณ์ใช้ระบบ Single Slot หรือโครงสร้างพาร์ติชันมาตรฐาน"
      }

    return when (method) {
      RootMethod.MAGISK ->
        listOf(
          GuideStep(
            stepNumber = 1,
            title = "สำรองข้อมูลและปลดล็อก Bootloader",
            description =
              "เปิด Developer Options -> เปิดใช้งาน OEM Unlocking และ USB Debugging จากนั้นเข้าสู่ Bootloader เพื่อปลดล็อกเครื่อง ($slotNote)",
            command = "adb reboot bootloader\nfastboot flashing unlock",
            warning =
              "การปลดล็อก Bootloader จะล้างข้อมูลทั้งหมดในเครื่อง (Factory Reset) ควรสำรองข้อมูลสำคัญก่อนทุกครั้ง",
          ),
          GuideStep(
            stepNumber = 2,
            title = "เตรียมไฟล์ $targetImage ให้ตรงกับ Build",
            description =
              "เนื่องจากเครื่องนี้ใช้ Android ${telemetry.androidRelease} (API ${telemetry.sdkInt}) สถาปัตยกรรม ${telemetry.primaryAbi} ให้แตกไฟล์ $targetImage จาก Firmware Official ที่ตรงรุ่น (${telemetry.model} / ${telemetry.deviceCodename}) มาวางไว้ในเครื่อง",
          ),
          GuideStep(
            stepNumber = 3,
            title = "ติดตั้งแอป Magisk และแพตช์ไฟล์อิมเมจ",
            description =
              "ติดตั้งแอป Magisk เวอร์ชันล่าสุด -> กด Install -> เลือก 'Select and Patch a File' แล้วชี้ไปที่ไฟล์ $targetImage เพื่อสร้างไฟล์ magisk_patched.img ในโฟลเดอร์ Download",
          ),
          GuideStep(
            stepNumber = 4,
            title = "แฟลชไฟล์ที่แพตช์แล้วผ่าน Fastboot",
            description =
              "คัดลอกไฟล์ magisk_patched.img กลับไปที่คอมพิวเตอร์ แล้วแฟลชลงในพาร์ติชัน ${targetImage.removeSuffix(".img")} ด้วยคำสั่ง Fastboot",
            command =
              "adb reboot bootloader\nfastboot flash ${targetImage.removeSuffix(".img")} magisk_patched.img\nfastboot reboot",
            warning =
              "ห้ามแฟลชผิดพาร์ติชัน หากระบบแจ้ง Bootloop ให้แฟลชไฟล์ $targetImage ต้นฉบับกลับคืนทันที",
          ),
          GuideStep(
            stepNumber = 5,
            title = "ยืนยันสิทธิ์ Root ใน RootForge",
            description =
              "เมื่อเปิดเครื่องกลับมา เปิดแอป Magisk เพื่อตรวจสอบการติดตั้งส่วนเสริมให้เสร็จสมบูรณ์ จากนั้นกลับมาที่หน้า 'ศูนย์ควบคุม' ของ RootForge แล้วกดปุ่มตรวจสอบ Root เพื่อใช้งานและกำหนดสิทธิ์รายแอป",
          ),
        )

      RootMethod.KERNELSU ->
        listOf(
          GuideStep(
            stepNumber = 1,
            title = "ตรวจสอบความเข้ากันได้ของ Kernel (GKI 2.0)",
            description =
              "KernelSU ทำงานในระดับ Linux Kernel โดยตรง ปัจจุบันเครื่องนี้รัน Kernel ${telemetry.kernelVersion} (${telemetry.primaryAbi}) รองรับ GKI 2.0 สำหรับ Android 12–16",
          ),
          GuideStep(
            stepNumber = 2,
            title = "ปลดล็อก Bootloader ด้วย Fastboot",
            description =
              "เปิด OEM Unlocking และ USB Debugging แล้วปลดล็อก Bootloader ของเครื่อง ${telemetry.model}",
            command = "adb reboot bootloader\nfastboot flashing unlock",
            warning = "ข้อมูลในเครื่องจะถูกล้างทั้งหมดเมื่อปลดล็อก Bootloader",
          ),
          GuideStep(
            stepNumber = 3,
            title = "เลือกวิธีติดตั้ง KernelSU LKM หรือ GKI",
            description =
              "ติดตั้งแอป KernelSU Manager: หากสถานะ Kernel รองรับ LKM (Loadable Kernel Module) สามารถแพตช์ $targetImage ผ่านแอปได้โดยตรง หรือดาวน์โหลด AnyKernel3 / boot.img ที่ตรงกับเวอร์ชัน Kernel ${telemetry.kernelVersion.substringBefore('-')}",
          ),
          GuideStep(
            stepNumber = 4,
            title = "แฟลช Kernel / Image ที่แพตช์แล้ว",
            description =
              "รีบูตเข้าสู่ Fastboot หรือ Custom Recovery แล้วแฟลชไฟล์อิมเมจที่ผ่านการแพตช์ KernelSU เรียบร้อยแล้ว",
            command =
              "fastboot flash ${targetImage.removeSuffix(".img")} kernelsu_patched.img\nfastboot reboot",
          ),
          GuideStep(
            stepNumber = 5,
            title = "กำหนดสิทธิ์แอปเฉพาะ (App Profile)",
            description =
              "KernelSU จะไม่ให้สิทธิ์ Root โดยอัตโนมัติกับทุกแอป คุณต้องเปิดสิทธิ์เฉพาะแอปที่ต้องการใน KernelSU Manager และตรวจสอบการทำงานร่วมกันได้ที่แท็บ 'จัดการแอป' ของ RootForge",
          ),
        )

      RootMethod.APATCH ->
        listOf(
          GuideStep(
            stepNumber = 1,
            title = "ตรวจสอบ Kernel และปลดล็อก Bootloader",
            description =
              "APatch รองรับ Kernel Linux 3.18 ถึง 6.x บนสถาปัตยกรรม ARM64 (${telemetry.primaryAbi}) เหมาะสำหรับเครื่องที่ไม่มี GKI boot image ให้ปลดล็อก Bootloader ก่อนเริ่มขั้นตอน",
            command = "adb reboot bootloader\nfastboot flashing unlock",
          ),
          GuideStep(
            stepNumber = 2,
            title = "ดึงไฟล์ boot.img ของระบบปัจจุบัน",
            description =
              "สำหรับ APatch ต้องใช้ไฟล์ boot.img ต้นฉบับของเครื่อง ${telemetry.model} (Android ${telemetry.androidRelease}) เพื่อฝัง KernelPatch เข้าไปใน Kernel Image",
          ),
          GuideStep(
            stepNumber = 3,
            title = "ตั้งค่า SuperKey และแพตช์ผ่าน APatch",
            description =
              "ติดตั้งแอป APatch -> กำหนด SuperKey (รหัสผ่านสำหรับ KernelPatch) -> เลือกไฟล์ boot.img เพื่อสร้างไฟล์ apatch_patched.img",
            warning = "จดจำ SuperKey ให้ดี เพราะจำเป็นต้องใช้ในการปลดล็อกสิทธิ์ในแอป APatch",
          ),
          GuideStep(
            stepNumber = 4,
            title = "แฟลช apatch_patched.img และบูตระบบ",
            description = "แฟลชไฟล์กลับเข้าไปในพาร์ติชัน boot ด้วย Fastboot",
            command = "fastboot flash boot apatch_patched.img\nfastboot reboot",
          ),
          GuideStep(
            stepNumber = 5,
            title = "เปิดระบบ AndroidPatch & ตรวจสอบใน RootForge",
            description =
              "เข้าแอป APatch กรอก SuperKey แล้วกด Install AndroidPatch จากนั้นกลับมาทดสอบสิทธิ์ uid=0 ใน RootForge",
          ),
        )
    }
  }
}
