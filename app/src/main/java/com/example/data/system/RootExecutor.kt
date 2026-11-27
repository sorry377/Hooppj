package com.example.data.system

import com.example.model.CommandResult
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class RootExecutor {

  suspend fun executeSuCommand(command: String, timeoutMs: Long = 5000L): CommandResult =
    executeProcess(listOf("su", "-c", command), command, timeoutMs)

  suspend fun executeShellCommand(command: String, timeoutMs: Long = 4000L): CommandResult =
    executeProcess(listOf("sh", "-c", command), command, timeoutMs)

  private suspend fun executeProcess(
    processArgs: List<String>,
    displayCommand: String,
    timeoutMs: Long,
  ): CommandResult =
    withContext(Dispatchers.IO) {
      var process: Process? = null
      try {
        process = ProcessBuilder(processArgs).start()
        val currentProcess = process

        val result =
          withTimeoutOrNull(timeoutMs) {
            coroutineScope {
              val stdoutDeferred = async(Dispatchers.IO) {
                BufferedReader(InputStreamReader(currentProcess.inputStream)).use { it.readText() }
              }
              val stderrDeferred = async(Dispatchers.IO) {
                BufferedReader(InputStreamReader(currentProcess.errorStream)).use { it.readText() }
              }
              val exitCode = currentProcess.waitFor()
              val stdout = stdoutDeferred.await().trim()
              val stderr = stderrDeferred.await().trim()
              CommandResult(
                command = displayCommand,
                exitCode = exitCode,
                stdout = stdout,
                stderr = stderr,
                success = exitCode == 0,
              )
            }
          }

        if (result == null) {
          currentProcess.destroyForcibly()
          CommandResult(
            command = displayCommand,
            exitCode = -1,
            stdout = "",
            stderr = "คำสั่งใช้เวลาเกินกำหนด (${timeoutMs}ms)",
            success = false,
          )
        } else {
          result
        }
      } catch (e: Exception) {
        process?.destroyForcibly()
        CommandResult(
          command = displayCommand,
          exitCode = -1,
          stdout = "",
          stderr = e.localizedMessage ?: "ไม่สามารถเรียกใช้ su daemon ได้",
          success = false,
        )
      }
    }
}
