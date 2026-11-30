package com.example.data.ai

import com.example.data.model.CodeDiagnostic
import com.example.data.model.DiagnosticSeverity
import com.example.data.model.ProjectItem
import com.example.data.model.ProjectType

object CodeDiagnosticsEngine {

    fun inspect(project: ProjectItem): List<CodeDiagnostic> {
        val findings = mutableListOf<CodeDiagnostic>()
        val html = project.previewHtml

        if (!html.contains("<!DOCTYPE html>", ignoreCase = true)) {
            findings.add(
                CodeDiagnostic(
                    severity = DiagnosticSeverity.WARNING,
                    title = "Missing HTML5 DOCTYPE",
                    detail = "Preview HTML should begin with <!DOCTYPE html> for standards-compliant rendering.",
                    autoFixable = true
                )
            )
        }
        if (!html.contains("viewport", ignoreCase = true)) {
            findings.add(
                CodeDiagnostic(
                    severity = DiagnosticSeverity.WARNING,
                    title = "Missing Mobile Viewport Meta",
                    detail = "Adding <meta name=\"viewport\"> ensures crisp mobile scaling.",
                    autoFixable = true
                )
            )
        }

        val openScripts = "<script".toRegex(RegexOption.IGNORE_CASE).findAll(html).count()
        val closeScripts = "</script>".toRegex(RegexOption.IGNORE_CASE).findAll(html).count()
        if (openScripts != closeScripts) {
            findings.add(
                CodeDiagnostic(
                    severity = DiagnosticSeverity.ERROR,
                    title = "Unbalanced <script> Tags",
                    detail = "Found $openScripts opening and $closeScripts closing <script> tags.",
                    autoFixable = true
                )
            )
        }

        val openBraces = project.sourceCode.count { it == '{' }
        val closeBraces = project.sourceCode.count { it == '}' }
        if (openBraces != closeBraces) {
            findings.add(
                CodeDiagnostic(
                    severity = DiagnosticSeverity.ERROR,
                    title = "Unbalanced Curly Braces in Source Code",
                    detail = "Source code has $openBraces '{' and $closeBraces '}' characters.",
                    autoFixable = true
                )
            )
        }

        if (project.type == ProjectType.ANDROID_APP) {
            if (!project.sourceCode.contains("package ")) {
                findings.add(
                    CodeDiagnostic(
                        severity = DiagnosticSeverity.WARNING,
                        title = "Missing Kotlin Package Declaration",
                        detail = "MainActivity.kt should declare a package at the top.",
                        autoFixable = true
                    )
                )
            }
            if (!project.sourceCode.contains("setContent")) {
                findings.add(
                    CodeDiagnostic(
                        severity = DiagnosticSeverity.ERROR,
                        title = "Missing Compose setContent Entry",
                        detail = "Android Compose Activity requires setContent { ... } inside onCreate.",
                        autoFixable = false
                    )
                )
            }
        }

        if (findings.isEmpty()) {
            findings.add(
                CodeDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    title = "All Checks Passed",
                    detail = "Structure, viewport, script tags, and brace balance look healthy.",
                    autoFixable = false
                )
            )
        }

        return findings
    }

    fun autoFix(project: ProjectItem): Pair<ProjectItem, List<String>> {
        val fixes = mutableListOf<String>()
        var html = project.previewHtml
        var source = project.sourceCode

        if (!html.contains("<!DOCTYPE html>", ignoreCase = true)) {
            html = "<!DOCTYPE html>\n$html"
            fixes.add("Added <!DOCTYPE html> header")
        }
        if (!html.contains("viewport", ignoreCase = true) && html.contains("<head>", ignoreCase = true)) {
            html = html.replaceFirst(
                "<head>",
                "<head>\n<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">",
                ignoreCase = true
            )
            fixes.add("Inserted responsive mobile viewport meta tag")
        }

        val openScripts = "<script".toRegex(RegexOption.IGNORE_CASE).findAll(html).count()
        val closeScripts = "</script>".toRegex(RegexOption.IGNORE_CASE).findAll(html).count()
        if (openScripts > closeScripts) {
            repeat(openScripts - closeScripts) {
                html = html.replace("</body>", "</script>\n</body>", ignoreCase = true)
            }
            fixes.add("Closed ${openScripts - closeScripts} unclosed <script> block(s)")
        }

        val openBraces = source.count { it == '{' }
        val closeBraces = source.count { it == '}' }
        if (openBraces > closeBraces) {
            source = source + "\n" + "}".repeat(openBraces - closeBraces)
            fixes.add("Balanced ${openBraces - closeBraces} missing closing brace(s)")
        }

        if (project.type == ProjectType.ANDROID_APP && !source.contains("package ")) {
            source = "package com.example.generated\n\n$source"
            fixes.add("Added Kotlin package declaration")
        }

        val updated = project.copy(
            previewHtml = html,
            sourceCode = source,
            detectedIssueCount = 0,
            updatedAt = System.currentTimeMillis()
        )
        return updated to fixes
    }
}
