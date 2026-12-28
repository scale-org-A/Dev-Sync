/** @type {import('tailwindcss').Config} */
export default {
    content: [
        "./index.html",
        "./src/**/*.{js,ts,jsx,tsx}",
    ],
    theme: {
        extend: {
            colors: {
                vscode: {
                    bg: "var(--vscode-editor-background, #1e1e1e)",
                    fg: "var(--vscode-editor-foreground, #cccccc)",
                    border: "var(--vscode-panel-border, #444444)",
                    hover: "var(--vscode-list-hoverBackground, #2a2d2e)",
                    active: "var(--vscode-list-activeSelectionBackground, #094771)",
                    sidebar: "var(--vscode-sideBar-background, #252526)",
                    buttonBg: "var(--vscode-button-background, #0e639c)",
                    buttonHover: "var(--vscode-button-hoverBackground, #1177bb)",
                    buttonFg: "var(--vscode-button-foreground, #ffffff)",
                    inputBg: "var(--vscode-input-background, #3c3c3c)",
                    inputFg: "var(--vscode-input-foreground, #cccccc)",
                    inputBorder: "var(--vscode-inputValidation-infoBorder, #55aafe)",
                    error: "var(--vscode-errorForeground, #f48771)",
                    success: "var(--vscode-testing-iconPassed, #73c991)",
                    warning: "var(--vscode-editorWarning-foreground, #cca700)",
                }
            }
        },
    },
    plugins: [],
}
