// Elements
const dropZone = document.getElementById('dropZone');
const fileInput = document.getElementById('fileInput');
const extractedText = document.getElementById('extractedText');
const translatedText = document.getElementById('translatedText');
const copyTextBtn = document.getElementById('copyTextBtn');
const clearTextBtn = document.getElementById('clearTextBtn');
const downloadBtn = document.getElementById('downloadBtn');
const statusIndicator = document.getElementById('statusIndicator');
const statusText = document.getElementById('statusText');
const alertBox = document.getElementById('alertBox');
const targetLanguage = document.getElementById('targetLanguage');
const targetLanguageBadge = document.getElementById('targetLanguageBadge');
const originalFormat = document.getElementById('originalFormat');

// Global variables to store file data
let currentFileContent = null;
let originalFileName = '';

// Event listeners
document.addEventListener('DOMContentLoaded', function() {
    dropZone.addEventListener('click', () => fileInput.click());
    dropZone.addEventListener('dragover', handleDragOver);
    dropZone.addEventListener('drop', handleDrop);
    fileInput.addEventListener('change', handleFileSelect);
    copyTextBtn.addEventListener('click', copyExtractedText);
    clearTextBtn.addEventListener('click', clearText);
    downloadBtn.addEventListener('click', downloadTranslatedFile);
    targetLanguage.addEventListener('change', updateTargetLanguageBadge);

    // Set initial target language badge
    updateTargetLanguageBadge();
});

function handleDragOver(e) {
    e.preventDefault();
    e.stopPropagation();
    dropZone.style.backgroundColor = '#f0f5ff';
}

function handleDrop(e) {
    e.preventDefault();
    e.stopPropagation();
    dropZone.style.backgroundColor = '';

    if (e.dataTransfer.files.length) {
        handleFile(e.dataTransfer.files[0]);
    }
}

function handleFileSelect(e) {
    if (e.target.files.length) {
        handleFile(e.target.files[0]);
    }
}

function handleFile(file) {
    // Validate file
    if (!isValidFile(file)) {
        showAlert('Please select a valid file (PDF, PPT, DOC, XLS, etc.)', 'error');
        return;
    }

    if (file.size > 50 * 1024 * 1024) {
        showAlert('File size exceeds 50MB limit', 'error');
        return;
    }

    // Store original file name
    originalFileName = file.name;

    // Show processing status
    showStatus('Extracting text from document...');

    // Prepare form data
    const formData = new FormData();
    formData.append('file', file);

    // Send file to server for extraction
    fetch('/api/upload', {
        method: 'POST',
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            // Store file content
            currentFileContent = data.fileContent;

            // Check if content is HTML (formatted) or plain text
            const content = data.fileContent.fullText;
            const isHtmlContent = content.includes('<html>') || content.includes('<p>');

            if (isHtmlContent) {
                // Display formatted content
                displayFormattedContent(content);
            } else {
                // Display plain text
                extractedText.value = content;
            }

            originalFormat.textContent = data.fileInfo.fileType.toUpperCase();

            // Enable buttons
            copyTextBtn.disabled = false;
            clearTextBtn.disabled = false;

            // Show success message with formatting info
            const formatMsg = isHtmlContent ?
                'Text extracted successfully with formatting preserved!' :
                'Text extracted successfully!';
            showAlert(formatMsg, 'success');

            hideStatus();
        } else {
            throw new Error(data.error || 'Failed to extract text');
        }
    })
    .catch(error => {
        hideStatus();
        showAlert('Error: ' + error.message, 'error');
        console.error('Error:', error);
    });
}

function displayFormattedContent(htmlContent) {
    // Create a preview container
    const previewContainer = document.createElement('div');
    previewContainer.id = 'formattedPreview';
    previewContainer.style.cssText = `
        border: 1px solid #ddd;
        border-radius: 6px;
        padding: 15px;
        max-height: 300px;
        overflow-y: auto;
        background: white;
        font-family: inherit;
        line-height: 1.4;
    `;

    // Extract body content from HTML
    let displayContent = htmlContent;
    if (htmlContent.includes('<body>')) {
        const bodyStart = htmlContent.indexOf('<body>') + 6;
        const bodyEnd = htmlContent.indexOf('</body>');
        displayContent = htmlContent.substring(bodyStart, bodyEnd);
    }

    previewContainer.innerHTML = displayContent;

    // Replace textarea with formatted preview
    const textSection = extractedText.parentElement;
    const textareaParent = extractedText.parentElement;

    // Hide original textarea
    extractedText.style.display = 'none';

    // Add formatted preview
    textareaParent.insertBefore(previewContainer, extractedText.nextSibling);

    // Add toggle button
    const toggleBtn = document.createElement('button');
    toggleBtn.textContent = 'View Raw Text';
    toggleBtn.className = 'btn btn-secondary';
    toggleBtn.style.marginTop = '10px';

    let showingRaw = false;
    toggleBtn.addEventListener('click', () => {
        if (showingRaw) {
            extractedText.style.display = 'none';
            previewContainer.style.display = 'block';
            toggleBtn.textContent = 'View Raw Text';
            showingRaw = false;
        } else {
            extractedText.style.display = 'block';
            extractedText.value = stripHtmlTags(htmlContent);
            previewContainer.style.display = 'none';
            toggleBtn.textContent = 'View Formatted';
            showingRaw = true;
        }
    });

    textareaParent.appendChild(toggleBtn);
}

function stripHtmlTags(html) {
    // Create a temporary div to extract text content
    const temp = document.createElement('div');
    temp.innerHTML = html;
    return temp.textContent || temp.innerText || '';
}

function copyExtractedText() {
    let textToCopy = '';

    // Check if we have formatted content
    const formattedPreview = document.getElementById('formattedPreview');
    if (formattedPreview && formattedPreview.style.display !== 'none') {
        // Copy formatted text as plain text
        textToCopy = stripHtmlTags(currentFileContent.fullText);
    } else {
        // Copy from textarea
        textToCopy = extractedText.value;
    }

    // Use modern clipboard API if available, fallback to older method
    if (navigator.clipboard) {
        navigator.clipboard.writeText(textToCopy).then(() => {
            showCopyFeedback();
        }).catch(() => {
            fallbackCopyText(textToCopy);
        });
    } else {
        fallbackCopyText(textToCopy);
    }
}

function fallbackCopyText(text) {
    // Create temporary textarea for copying
    const tempTextArea = document.createElement('textarea');
    tempTextArea.value = text;
    document.body.appendChild(tempTextArea);
    tempTextArea.select();
    document.execCommand('copy');
    document.body.removeChild(tempTextArea);
    showCopyFeedback();
}

function showCopyFeedback() {
    const originalText = copyTextBtn.textContent;
    copyTextBtn.textContent = 'Copied!';
    setTimeout(() => {
        copyTextBtn.textContent = originalText;
    }, 2000);
    showAlert('Text copied to clipboard', 'success');
}

function clearText() {
    // Clear textarea
    extractedText.value = '';
    extractedText.style.display = 'block';

    // Remove formatted preview if exists
    const formattedPreview = document.getElementById('formattedPreview');
    if (formattedPreview) {
        formattedPreview.remove();
    }

    // Remove toggle button if exists
    const toggleButtons = document.querySelectorAll('button');
    toggleButtons.forEach(btn => {
        if (btn.textContent === 'View Raw Text' || btn.textContent === 'View Formatted') {
            btn.remove();
        }
    });

    translatedText.value = '';
    copyTextBtn.disabled = true;
    clearTextBtn.disabled = true;
    downloadBtn.disabled = true;

    // Clear stored data
    currentFileContent = null;
    originalFileName = '';
}

function downloadTranslatedFile() {
    if (!translatedText.value.trim()) {
        showAlert('Please enter translated text before downloading', 'error');
        return;
    }

    showStatus('Generating translated file...');

    // Prepare request data
    const requestData = {
        originalFileName: originalFileName,
        translatedText: translatedText.value,
        targetLanguage: targetLanguage.value
    };

    // Send translation to server for file generation
    fetch('/api/translate', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(requestData)
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            // Trigger download
            const link = document.createElement('a');
            link.href = data.downloadUrl;
            link.download = data.fileName;
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);

            showAlert('Translated file downloaded successfully!', 'success');
        } else {
            throw new Error(data.error || 'Failed to generate translated file');
        }
    })
    .catch(error => {
        showAlert('Error: ' + error.message, 'error');
        console.error('Error:', error);
    })
    .finally(() => {
        hideStatus();
    });
}

function updateTargetLanguageBadge() {
    const selectedOption = targetLanguage.options[targetLanguage.selectedIndex];
    targetLanguageBadge.textContent = selectedOption.textContent.toUpperCase();
}

function isValidFile(file) {
    const validExtensions = ['.pdf', '.ppt', '.pptx', '.doc', '.docx', '.xls', '.xlsx', '.txt', '.html', '.htm', '.rtf', '.md'];
    const fileName = file.name.toLowerCase();
    return validExtensions.some(ext => fileName.endsWith(ext));
}

function showAlert(message, type) {
    const alertIcon = type === 'error' ? '⚠️' : '✓';
    alertBox.innerHTML = `
        <div class="alert alert-${type}">
            <span class="alert-icon">${alertIcon}</span>
            ${message}
        </div>
    `;

    // Auto-hide success messages after 5 seconds
    if (type === 'success') {
        setTimeout(() => {
            alertBox.innerHTML = '';
        }, 5000);
    }
}

function showStatus(message) {
    statusText.textContent = message;
    statusIndicator.style.display = 'flex';
}

function hideStatus() {
    statusIndicator.style.display = 'none';
}