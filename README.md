# SentinelClan

**Java-Based Desktop Event Detection and Notification System**

SentinelClan is an independent software engineering project focused on desktop monitoring, computer vision, optical character recognition (OCR), event processing, and automated notifications.

The application captures desktop screenshots, analyzes visual and textual information, identifies relevant events, processes alerts, and sends notifications through Discord Webhooks.

The project demonstrates the integration of Java, Spring Boot, OpenCV, Tesseract OCR, and external communication services in a modular application.

## Disclaimer

SentinelClan is an independent software project developed for educational, research, and portfolio purposes.

This project is not affiliated with, endorsed by, sponsored by, or associated with any third-party company, organization, or service.

All third-party trademarks, names, logos, software, and intellectual property remain the property of their respective owners.

SentinelClan does not claim ownership of third-party intellectual property.

The project is presented solely as a demonstration of software engineering skills, including Java development, computer vision, optical character recognition (OCR), event processing, and external service integration.

Users are responsible for ensuring that their use of the software complies with all applicable laws, licenses, and third-party terms of service.

## Main Features

### Desktop Screen Capture
- Automated screenshot capture using `java.awt.Robot`.
- Immediate capture when the application starts.
- Periodic screenshot capture every 30 seconds.
- PNG image storage for diagnostic and analysis purposes.

### Computer Vision
- Image processing using OpenCV.
- Visual indicator detection.
- Dedicated business conflict detection.
- Image analysis and visual pattern recognition.

### OCR Processing
- Text recognition using Tesseract OCR.
- Screenshot text extraction.
- Processing of recognized content for event identification.

### Event Detection and Processing
- Domain-based event representation through `GameAlert`.
- Alert parsing and event classification.
- Dedicated `BUSINESS_CONFLICT` event classification.
- Independent processing flows for different event categories.

### Alert Management
- Centralized alert processing.
- Notification deduplication.
- Event-specific notification handling.
- Diagnostic information for detection analysis.

### Discord Integration
- Automated notifications through Discord Webhooks.
- Separate notification flows for base alerts and business conflict events.
- Integration between event processing and external communication.

## Architecture Overview

The application separates desktop capture, image analysis, OCR, event detection, alert processing, and external notification responsibilities.

```text
             Desktop Screen
                   |
                   v
             Screen Capture
              AWT Robot
                   |
                   v
             Image Analysis
                   |
          +--------+--------+
          |                 |
          v                 v
    Visual Detection       OCR
       OpenCV           Tesseract
          |                 |
          v                 v
    Visual Events      Text Extraction
          |                 |
          +--------+--------+
                   |
                   v
            Event Processing
                   |
                   v
                GameAlert
                   |
                   v
          Alert Classification
                   |
                   v
           Alert Deduplication
                   |
                   v
            Discord Integration
                   |
                   v
              Notifications
```

## Event Classification

SentinelClan processes different event categories through independent detection and notification flows.

| Event Type | Description |
|---|---|
| Base Alerts | Processes relevant base-related events identified through text recognition and parsing. |
| `BUSINESS_CONFLICT` | Identifies visual indicators associated with business conflict events. |

The dedicated `BUSINESS_CONFLICT` event type allows this incident to be handled independently, with its own notification behavior and deduplication rules.

## Technologies

| Technology | Purpose |
|---|---|
| Java 21+ | Main programming language |
| Spring Boot | Application framework |
| Maven 3.9+ | Dependency and build management |
| Java AWT Robot | Desktop screen capture |
| OpenCV | Computer vision and image processing |
| Tesseract OCR | Optical character recognition |
| JUnit 5 | Automated testing |
| Discord Webhooks | External notification integration |

## Requirements

- JDK 21 or higher.
- Apache Maven 3.9 or higher.
- Tesseract OCR.
- OpenCV dependencies configured in the project.
- Windows desktop environment for the current screen capture implementation.
- Discord Webhook URL for notification integration.

## Installation and Execution

Clone the repository:

```bash
git clone https://github.com/YOUR_USERNAME/SentinelClan.git
```

Navigate to the project directory:

```bash
cd SentinelClan
```

### Run Tests

Execute the automated test suite:

```bash
mvn clean test
```

### Compile the Application

```bash
mvn clean compile
```

### Run the Application

```bash
mvn exec:java
```

The application captures the screen immediately and continues taking screenshots every 30 seconds.

Screenshots are stored in the `captures/` directory.

Use `Ctrl+C` to stop the application.

## Testing

The project includes automated tests covering core application components, event detection, OCR processing, and alert handling.

Latest recorded test execution:

| Metric | Result |
|---|---:|
| Tests executed | 78 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 1 |
| Build status | SUCCESS |

In addition to automated testing, both base alert notifications and business conflict notifications have been manually validated through Discord.

These results correspond to a recorded local execution and do not guarantee that every possible runtime scenario has been tested.

## Project Structure

The initial application structure was organized as follows:

```text
com.robrun.sentinel
├── capture
│   └── ScreenCaptureService.java
├── domain
│   └── GameAlert.java
├── parser
│   └── AlertParser.java
└── SentinelApplication.java
```

The application has subsequently evolved with additional components for visual detection, OCR, alert processing, and Discord integration.

Refer to the source code for the current package structure.

## Configuration and Security

Sensitive configuration values, including Discord Webhook URLs, must be provided through environment variables or external configuration files.

Never commit the following information:

- Discord Webhook URLs.
- API keys or access tokens.
- Passwords or credentials.
- Private screenshots or diagnostic captures.
- Personal configuration files.

## Known Limitations

- Screen capture behavior when the monitor is turned off depends on Windows and the graphics driver.
- Captured PNG files should be visually inspected to verify that they contain valid screen content rather than black or frozen images.
- Detection accuracy depends on screenshot quality and the visual conditions of the analyzed events.
- The current implementation is designed around desktop screen capture.

## Project Status

SentinelClan is an evolving software engineering portfolio project.

Its current implementation includes:

- Periodic desktop screen capture.
- Visual event detection using OpenCV.
- OCR processing using Tesseract.
- Base alert processing.
- Business conflict detection.
- Event classification and deduplication.
- Discord notification integration.
- Automated testing.

## Future Improvements

- Improve visual detection accuracy.
- Expand OCR recognition and text extraction.
- Add new event detection modules.
- Improve diagnostic and monitoring capabilities.
- Extend event processing and notification management.
- Further decouple event detection from individual capture sources.

## Author

Developed as an independent software engineering portfolio project.

**Technologies:** Java · Spring Boot · OpenCV · Tesseract OCR · Java AWT Robot · Maven · JUnit 5 · Discord Webhooks