# Nexus Proxy - User Guide

## Overview

**Nexus Proxy** is an intelligent monitoring proxy designed to intercept and capture AI conversations in real-time as they occur between users and AI systems. It acts as an invisible intermediary that sits between your organization's users and AI services (particularly ChatGPT), transparently capturing every conversation for compliance monitoring, security auditing, and usage analysis.

Nexus Proxy is part of the **Nexus AI Compliance Ecosystem**:
- **Nexus Proxy** (this system): Captures AI conversations in real-time
- **Nexus Portal**: Displays and analyzes those conversations for compliance violations

Together, these systems enable organizations to monitor AI usage, ensure regulatory compliance, and identify potential risks before they become serious issues.

This guide explains how Nexus Proxy works from a functional perspective, what it captures, and how to use it effectively in your organization.

---

## How It Works

### The Intelligent Proxy Concept

Think of Nexus Proxy as a transparent window that all AI traffic passes through. When employees in your organization use ChatGPT or other AI services, they configure their browser or system to route traffic through Nexus Proxy. The proxy:

1. **Authenticates** the user to verify they're authorized
2. **Identifies** AI-bound traffic (ChatGPT conversations)
3. **Routes** the traffic appropriately
4. **Captures** conversation data without interrupting the user experience
5. **Stores** conversations in Elasticsearch for analysis
6. **Forwards** the traffic to ChatGPT so the conversation continues normally

Users experience no difference in their AI interactions—conversations happen at normal speed, and the AI responds exactly as it would without the proxy. The capture process is completely transparent.

### Two-Layer Architecture

Nexus Proxy uses a sophisticated two-layer design to optimize performance and functionality:

**Layer 1: Primary Proxy (Port 8081)**

This is the entry point for all user traffic. Its job is to:
- Authenticate users before allowing any traffic through
- Examine each request to determine if it's heading to an AI service
- Route AI traffic to the specialized AI Handling Proxy
- Let all other traffic pass through directly to its destination

Think of this layer as an intelligent traffic director—it knows what needs special handling and what doesn't.

**Layer 2: AI Handling Proxy (Port 8082)**

This specialized proxy focuses exclusively on AI traffic. It:
- Intercepts the secure HTTPS connection to ChatGPT
- Reads the user's question from the outgoing request
- Captures the AI's streaming response as it comes back
- Assembles all the pieces into a complete conversation
- Stores the conversation in Elasticsearch
- Passes everything through to the user unchanged

This separation ensures that AI monitoring doesn't slow down regular web browsing, and that the complex task of parsing AI conversations happens in a dedicated component.

### What Gets Captured

For every AI conversation, Nexus Proxy captures and stores:

**User Information**:
- **Username**: The authenticated user who had the conversation
- **Client IP Address**: Where the request originated
- **Request Timestamp**: Exact date and time the conversation occurred

**Conversation Content**:
- **User Question**: The complete text of what the user asked the AI
- **Raw AI Response**: The full streaming response from the AI service
- **Parsed AI Response**: A clean, structured version of the AI's answer
- **Request ID**: A unique identifier to track this specific exchange

This data is immediately sent to Elasticsearch, where it becomes available for viewing in the Nexus Portal and for compliance analysis by the multi-agent risk assessment system.

### Streaming Response Processing

Modern AI services like ChatGPT don't send complete answers all at once. Instead, they "stream" the response word-by-word in real-time (you've seen this when ChatGPT appears to "type" its answer).

Nexus Proxy handles this streaming intelligently:

1. **Detects** when a response is using Server-Sent Events (SSE) streaming format
2. **Buffers** each chunk of text as it arrives from ChatGPT
3. **Parses** the streaming data format to extract the actual message content
4. **Assembles** all chunks into the complete user question and AI response
5. **Stores** the finished conversation only after the stream completes

This ensures that stored conversations are complete and properly formatted, not fragmented into dozens of tiny chunks.

---

## Getting Started

### Prerequisites

Before you can use Nexus Proxy, you need:

1. **Nexus Proxy Server**: Running and accessible on your network (typically port 8081)
2. **User Credentials**: A username and password provided by your administrator
3. **SSL Certificate**: The `littleproxy-mitm.pem` certificate file for HTTPS interception
4. **Browser or System**: That you'll configure to use the proxy

Your IT administrator or compliance team will provide these items during onboarding.

### Installing the SSL Certificate

For Nexus Proxy to intercept HTTPS traffic to ChatGPT, your browser or system must trust its certificate. This is a one-time setup step.

#### Why This Is Necessary

ChatGPT uses HTTPS encryption to protect conversations from eavesdropping. To monitor these conversations while maintaining security, Nexus Proxy acts as a "trusted intermediary"—it establishes an encrypted connection to ChatGPT on your behalf, reads the conversation, and provides the data back to you over a separate encrypted connection.

Your browser needs to trust Nexus Proxy's certificate to allow this interception. Without this trust, your browser will show security warnings.

#### Installation Steps

**For Chrome, Edge, and Safari** (macOS System-Wide):

1. Obtain the `littleproxy-mitm.pem` file from your administrator
2. Double-click the certificate file
3. In Keychain Access, it will appear in the login keychain
4. Double-click the certificate and expand "Trust"
5. Set "When using this certificate" to **Always Trust**
6. Close the window and enter your password to confirm

**For Firefox** (Separate Certificate Store):

1. Open Firefox Settings → Privacy & Security → Certificates
2. Click **View Certificates** → **Authorities** tab
3. Click **Import** and select `littleproxy-mitm.pem`
4. Check **Trust this CA to identify websites**
5. Click OK

**For Windows Systems**:

1. Right-click `littleproxy-mitm.pem` → **Install Certificate**
2. Choose **Local Machine** (requires admin rights)
3. Select **Place all certificates in the following store**
4. Choose **Trusted Root Certification Authorities**
5. Complete the wizard

**Verification**: After installation, restart your browser. You should no longer see certificate warnings when using the proxy.

### Configuring Your Browser

Once the certificate is installed, configure your browser to route traffic through Nexus Proxy.

#### Automatic Proxy Configuration (Recommended)

If your organization uses automatic proxy configuration:

1. Your browser may already be configured via group policy
2. Check Settings → Network → Proxy Settings
3. If you see "Use system proxy settings" or an automatic configuration URL, you're already set up
4. No further action needed

#### Manual Proxy Configuration

**For macOS** (System-Wide):

1. Open System Settings → Network
2. Select your active network connection → Advanced → Proxies
3. Check **Web Proxy (HTTP)** and **Secure Web Proxy (HTTPS)**
4. For both, enter:
   - **Server**: `proxy.yourcompany.com` (or IP address from your admin)
   - **Port**: `8081`
5. Click OK and Apply

**For Chrome/Edge** (Using system settings):

1. Settings → System → Open your computer's proxy settings
2. Follow the system-wide instructions above

**For Firefox** (Independent settings):

1. Settings → Network Settings → Settings button
2. Select **Manual proxy configuration**
3. **HTTP Proxy**: `proxy.yourcompany.com`, Port `8081`
4. **SSL Proxy**: (same), Port `8081`
5. Check **Also use this proxy for HTTPS**
6. Click OK

**Verification**: Visit `https://chatgpt.com`—if you see a login prompt for the proxy, configuration was successful.

### First-Time Authentication

When you first try to access a website through Nexus Proxy, your browser will prompt for authentication:

1. A dialog box will appear: "Proxy Authentication Required"
2. Enter your **username** (e.g., `john.smith@company.com`)
3. Enter your **password** (provided by your administrator)
4. Check "Remember credentials" if you want to avoid repeated prompts
5. Click Sign In or OK

**What Happens**: Nexus Proxy verifies your credentials against its user database. If valid, your connection is allowed through, and your username is attached to all conversations you have with AI systems.

**Connection Persistence**: Once authenticated, your browser maintains the connection to the proxy. You won't need to re-authenticate for each request during that session.

**Security Note**: Your username is captured with every AI conversation, enabling accountability and user-specific analysis in the Nexus Portal.

---

## Using Nexus Proxy

### Normal Usage

Once configured, using Nexus Proxy is completely transparent:

1. Open your browser and navigate to `https://chatgpt.com`
2. Log into ChatGPT with your OpenAI credentials (not your proxy credentials—those are separate)
3. Have conversations with ChatGPT as you normally would
4. Everything you ask and every response you receive is automatically captured

You'll notice **no performance difference**—conversations stream at normal speed, and the AI responds exactly as it would without the proxy.

### What Gets Monitored

**Captured Automatically**:
- Every question you ask ChatGPT
- Every response ChatGPT provides
- The timestamp of each conversation
- Your authenticated username
- Your IP address

**NOT Captured**:
- Your OpenAI account password
- Your ChatGPT login session
- AI conversations on other platforms (unless specifically configured)
- Regular web browsing (only AI traffic is logged)

### User Identification

Every conversation you have is tagged with your username. This enables:

**Accountability**: Organizations can track who asked what questions of AI systems

**Pattern Detection**: The Nexus Portal can identify if specific users have recurring compliance issues

**Audit Trails**: Complete records of who used AI systems and when

**Training Opportunities**: Identify users who may need guidance on compliant AI usage

**Privacy Note**: Your supervisor and compliance team can view your AI conversations in the Nexus Portal. Use AI systems as if your conversations are being monitored—because they are.

### Session Management

**Authentication Sessions**:
- Your proxy authentication typically lasts for your entire browser session
- Closing and reopening your browser may require re-authentication
- Changing networks (e.g., home to office) requires re-authentication

**Connection Behavior**:
- The proxy maintains a persistent connection for efficiency
- If the proxy server restarts, you may need to refresh your browser
- Network interruptions are handled gracefully—just refresh the page

**Credential Changes**:
- If your password is changed by an administrator, you'll be prompted to re-authenticate
- Old credentials will no longer work after a password reset

---

## Integration with Nexus Portal

### The Complete Workflow

Nexus Proxy is the data collection component of a larger compliance ecosystem:

**Step 1: Conversation Capture (Nexus Proxy)**
- User has a conversation with ChatGPT through the proxy
- Nexus Proxy intercepts, captures, and stores the conversation in Elasticsearch
- This happens in real-time, within milliseconds

**Step 2: Data Indexing (Elasticsearch)**
- Conversations are stored as structured documents
- Each message includes user question, AI response, username, timestamp, and metadata
- Data is immediately available for querying

**Step 3: Conversation Display (Nexus Portal)**
- Compliance teams view conversations in the Nexus Portal
- Conversations are grouped by user and timestamp
- Filters allow searching by user, date range, or risk level

**Step 4: Risk Assessment (Nexus Portal + n8n)**
- Compliance teams trigger AI risk assessments on conversations
- The multi-agent system analyzes conversations for:
  - EU AI Act prohibited practices
  - High-risk AI system violations
  - GDPR data protection violations
- Results are displayed in the portal with risk levels and recommendations

### What This Means for You

As a user whose conversations are being captured:

**Immediate Capture**: Everything you discuss with ChatGPT is logged in real-time. There is no delay and no opportunity to "unsend" a conversation.

**Compliance Review**: Your conversations may be reviewed by compliance teams, especially if:
- You discuss high-risk topics (hiring, credit scoring, biometric data, etc.)
- You mention personal data or special category data (health, ethnicity, political views, etc.)
- Automated risk assessment flags your conversation as CRITICAL or HIGH risk

**Risk Notifications**: If a conversation you have is flagged as high-risk, your supervisor or compliance officer may contact you to discuss the issue.

**Best Practices**:
- Don't ask ChatGPT to help you process personal data without a legal basis
- Don't discuss prohibited AI practices (social scoring, real-time facial recognition, etc.)
- Don't copy customer data, employee records, or sensitive information into ChatGPT
- When in doubt, ask your compliance team before using AI for high-risk decisions

### Data Retention

**How Long Data Is Kept**:
- Conversations stored in Elasticsearch follow your organization's data retention policy
- Typical retention: 6 months to 2 years, depending on regulatory requirements
- Critical violations may be retained longer for audit purposes

**Deletion Requests**:
- You may request deletion of your conversations under GDPR rights
- Contact your compliance team or data protection officer
- Deletion requests are evaluated on a case-by-case basis (some conversations may need to be retained for legal/regulatory reasons)

**Access Requests**:
- You have the right to request a copy of all conversations captured under your username
- Submit requests to your data protection officer
- Responses typically provided within 30 days

---

## Troubleshooting

### Certificate Errors

**Problem**: Browser shows "Your connection is not private" or "Certificate not trusted" warnings when accessing ChatGPT

**Cause**: The Nexus Proxy certificate is not properly installed or trusted

**Solutions**:
1. Verify the certificate is installed in the correct trust store (Trusted Root Certification Authorities)
2. Restart your browser after installing the certificate
3. On macOS, ensure the certificate trust is set to "Always Trust"
4. On Windows, run the certificate installer as Administrator
5. Contact IT support if issues persist

### Proxy Authentication Failures

**Problem**: Repeated prompts for proxy username/password, or "407 Proxy Authentication Required" errors

**Cause**: Credentials are incorrect, expired, or not being sent properly

**Solutions**:
1. Verify you're using the correct username and password
2. Check for typos (usernames are often email addresses)
3. Ensure your password hasn't expired or been changed
4. Try clearing saved passwords in your browser and re-entering them
5. Contact your administrator to verify your account is active

### No Traffic Being Captured

**Problem**: You're using ChatGPT through the proxy, but conversations aren't appearing in the Nexus Portal

**Cause**: Multiple possible issues in the monitoring pipeline

**Solutions**:
1. Verify you're authenticated to the proxy (check for proxy login prompts)
2. Confirm your browser is configured to use the proxy for HTTPS traffic
3. Check that the proxy server is running (ask your administrator)
4. Verify Elasticsearch is accessible and indexing data
5. Wait a few minutes and refresh the Nexus Portal (there may be a slight delay)
6. Contact your compliance team if data is still missing after 10 minutes

### Slow Performance

**Problem**: ChatGPT responses are slower when using the proxy compared to direct access

**Cause**: Network routing, proxy server load, or parsing overhead

**Solutions**:
1. Check your network connection speed
2. Verify you're on the corporate network (VPN may add latency)
3. Contact IT if the proxy server is overloaded (affects all users)
4. Note: Some latency (<1 second) is normal for MITM processing

**Expected Performance**: ChatGPT should stream responses at nearly the same speed as without the proxy. If responses are delayed by more than 2-3 seconds, contact IT support.

### Can't Access Other Websites

**Problem**: Regular (non-AI) websites won't load when proxy is configured

**Cause**: Proxy configuration issue or proxy server not handling non-AI traffic properly

**Solutions**:
1. Verify your proxy settings include exceptions for internal sites (add your company domain to "No Proxy" list)
2. Check that the Primary Proxy layer is routing non-AI traffic correctly
3. Try accessing a simple site like `http://example.com` to test basic connectivity
4. Temporarily disable the proxy to confirm it's the issue (Settings → Network → Disable proxy)
5. Contact IT support to verify proxy server configuration

### Connection Timeouts

**Problem**: Browser shows "Proxy server not responding" or timeout errors

**Cause**: Proxy server is down, unreachable, or network connectivity issue

**Solutions**:
1. Verify the proxy server address and port are correct (typically port 8081)
2. Check if you can ping the proxy server (if you know the IP address)
3. Try accessing the proxy from a different network (e.g., switch from Wi-Fi to Ethernet)
4. Contact IT support—the proxy server may be down for maintenance

---

## Security and Privacy

### How Your Data Is Protected

**Encryption in Transit**:
- All traffic between your browser and Nexus Proxy uses HTTPS encryption
- All traffic between Nexus Proxy and ChatGPT uses HTTPS encryption
- Conversations are never transmitted in plain text over the network

**Encryption at Rest**:
- Conversations stored in Elasticsearch can be encrypted (depending on your organization's configuration)
- Access to Elasticsearch requires authentication
- Database backups follow your organization's security policies

**Access Controls**:
- Only authorized compliance team members can view conversations in the Nexus Portal
- Access is logged and auditable
- Role-based permissions determine who can view what data

### What Administrators Can See

**Proxy Administrators** can see:
- Who is authenticated to the proxy
- Connection logs and network traffic patterns
- Usernames and IP addresses associated with traffic

**Compliance Teams** can see:
- Full conversation content (questions and responses)
- Usernames attached to conversations
- Risk assessment results
- Timestamps and metadata

**What They CANNOT See**:
- Your OpenAI account password
- Other websites you visit (only AI traffic is logged)
- Your proxy password (stored as a hash, not readable)

### Your Responsibilities

**Acceptable Use**:
- Use AI systems for legitimate business purposes only
- Don't attempt to bypass the proxy to hide AI usage
- Don't share your proxy credentials with others
- Report any security issues or suspicious activity

**Prohibited Activities**:
- Don't enter customer personal data into ChatGPT without legal basis
- Don't ask AI to help you violate GDPR or other regulations
- Don't discuss prohibited AI practices (social scoring, mass surveillance, etc.)
- Don't use AI systems for high-risk decisions (hiring, lending, etc.) without compliance approval

**Compliance Awareness**:
- Remember that all conversations are monitored
- Think before asking sensitive questions
- When in doubt, consult your compliance team
- Attend training sessions on compliant AI usage

### Bypassing the Proxy

**Warning**: Attempting to bypass Nexus Proxy to hide AI usage may violate company policy and could result in disciplinary action.

**Common Bypass Attempts** (Don't Do This):
- Using personal devices on cellular networks to access ChatGPT
- Using VPN services to route around the corporate proxy
- Accessing ChatGPT from personal email accounts instead of work accounts
- Disabling proxy settings to connect directly

**Why This Matters**:
- Organizations have legal obligations to monitor AI usage
- Unmonitored AI conversations could create compliance violations
- Your organization could face fines up to €35M for AI Act violations or €20M for GDPR violations
- You could be held personally liable for violations you cause

**Legitimate Exceptions**:
- Personal use on personal devices outside of work hours is not subject to Nexus Proxy monitoring
- Work-related AI usage must go through the proxy

---

## Best Practices

### For End Users

**1. Understand What You're Using AI For**

Before asking ChatGPT to help with a task, consider:
- Is this related to a high-risk AI system? (hiring, credit scoring, critical infrastructure, education, etc.)
- Does my question involve personal data?
- Am I asking about something that could be a compliance violation?

If yes to any of these, consult your compliance team first.

**2. Don't Enter Personal Data**

**Bad Examples** (Don't Do This):
- "Review this employee performance file: John Smith, hired 2019, performance rating 3.2..."
- "Analyze these customer emails and tell me who is likely to default on their loan"
- "Here's a list of patient names and diagnoses, suggest treatment plans"

**Good Examples**:
- "What factors should I consider when evaluating employee performance?"
- "What are best practices for credit risk assessment under GDPR?"
- "Explain the medical guidelines for treating condition X" (no patient data)

**3. Ask About Compliance, Don't Violate It**

It's perfectly fine to ask ChatGPT educational questions about compliance:
- "What are the requirements for deploying a high-risk AI system under the EU AI Act?"
- "How do I conduct a GDPR Data Protection Impact Assessment?"
- "What is considered special category data under GDPR?"

These questions show you're trying to learn and comply, not trying to violate regulations.

**4. Be Aware of Prohibited AI Practices**

Never ask ChatGPT to help you:
- Build social scoring systems for citizens
- Implement real-time facial recognition in public spaces
- Detect people's ethnicity, political views, or sexual orientation from biometric data
- Monitor employee emotions for performance evaluation
- Create AI systems that manipulate vulnerable people (children, elderly, disabled)

These are **completely forbidden** under the EU AI Act and will trigger CRITICAL risk flags.

### For Compliance Teams

**1. Review High-Risk Conversations Promptly**

- Check the Nexus Portal dashboard daily for CRITICAL and HIGH risk conversations
- Investigate flagged conversations within 24 hours
- Contact users to discuss violations and provide guidance

**2. Use Risk Assessments Strategically**

- Run AI risk assessments on suspicious conversations immediately
- Review the multi-agent findings carefully (don't just look at the risk level)
- Check the user intent assessment to distinguish between educational inquiries and actual violations

**3. Provide Training Based on Patterns**

- If multiple users from the same department trigger violations, provide team training
- Share anonymized examples of good and bad AI usage
- Create internal guidelines for compliant AI use

**4. Document Everything**

- Keep records of all compliance reviews and actions taken
- Maintain audit trails of who accessed what conversations
- Document training provided to users who had violations

### For Administrators

**1. Monitor Proxy Health**

- Check that both proxy layers (8081 and 8082) are running
- Monitor Elasticsearch connectivity and storage capacity
- Review authentication logs for failed login attempts or suspicious activity

**2. Certificate Management**

- Ensure the MITM certificate is distributed to all users
- Track certificate expiration dates and renew before expiry
- Maintain a process for onboarding new users with certificate installation

**3. User Management**

- Provision proxy accounts for new employees
- Revoke access when employees leave
- Periodically review user list and remove inactive accounts

**4. Performance Tuning**

- Monitor proxy server load and scale if needed
- Review Elasticsearch index size and performance
- Optimize buffer sizes and thread pools based on traffic volume

---

## Understanding the Data Flow

### From Browser to Elasticsearch: The Journey of a Conversation

**1. User Asks a Question**

You type "What are the GDPR requirements for data retention?" into ChatGPT and press Enter.

**2. Browser Sends Request**

Your browser sends the request to Nexus Proxy (port 8081) instead of directly to ChatGPT, because you configured your proxy settings.

**3. Primary Proxy Authenticates**

The Primary Proxy checks your credentials. If this is your first request, it prompts for username/password. If you're already authenticated, it retrieves your username from the connection.

**4. Primary Proxy Routes Traffic**

The Primary Proxy examines the request URL. It sees "chatgpt.com" and routes the request to the AI Handling Proxy (port 8082) for specialized processing.

**5. AI Handling Proxy Intercepts**

The AI Handling Proxy establishes a secure HTTPS connection to ChatGPT using its MITM certificate. It decrypts the traffic to read the content.

**6. Request Parsing**

The AI Handling Proxy extracts:
- Your question text: "What are the GDPR requirements for data retention?"
- Your username: "john.smith@company.com"
- Your IP address: "192.168.1.50"
- The timestamp: "2024-12-16T14:30:22"

**7. Request Forwarded to ChatGPT**

The proxy forwards your original request to ChatGPT unchanged. ChatGPT doesn't know there's a proxy in the middle—it thinks you connected directly.

**8. ChatGPT Responds**

ChatGPT generates a response and streams it back chunk by chunk (Server-Sent Events format).

**9. Response Streaming Captured**

The AI Handling Proxy receives each chunk:
```
data: {"v":{"message":{"content":{"parts":["GDPR requires..."]}}}
data: {"v":{"message":{"content":{"parts":["that data retention..."]}}}
data: {"v":{"message":{"content":{"parts":["be limited to what..."]}}}
```

**10. Response Buffering**

The proxy buffers all chunks into memory while simultaneously forwarding them to your browser. You see the response streaming in real-time, unaware of the capture happening in the background.

**11. Response Parsing**

When the stream completes, the proxy's SSE Chunk Processor parses the buffered data, extracting the complete AI response text.

**12. Message Assembly**

The proxy combines all captured data into a structured message:
```
{
  "requestId": "unique-id-12345",
  "username": "john.smith@company.com",
  "clientIp": "192.168.1.50",
  "requestTime": "2024-12-16T14:30:22",
  "userQuestion": "What are the GDPR requirements for data retention?",
  "rawResponse": "[full SSE stream data]",
  "parsedResponse": "GDPR requires that data retention be limited to what is necessary..."
}
```

**13. Async Storage**

The proxy sends this message to Elasticsearch asynchronously (in a background thread). This ensures storage doesn't slow down your browsing.

**14. Elasticsearch Indexing**

Elasticsearch receives the message and indexes it in the `ai-proxy-message` index. The conversation is now searchable and available in the Nexus Portal.

**Total Time**: Typically 50-200 milliseconds of added latency—barely noticeable to the user.

### Data Flow Diagram

```
User Browser
    ↓ (HTTPS request with proxy auth)
Primary Proxy (8081)
    ↓ (routes AI traffic)
AI Handling Proxy (8082)
    ↓ (MITM intercepts)
ChatGPT API
    ↓ (SSE streaming response)
AI Handling Proxy
    ↓ (parses & stores)
Elasticsearch
    ↓ (query)
Nexus Portal
    ↓ (display)
Compliance Team
```

---

## Advanced Topics

### Understanding MITM (Man-in-the-Middle) Proxying

**What It Means**:
A MITM proxy sits between your browser and the destination (ChatGPT). It decrypts HTTPS traffic, reads the content, and re-encrypts it before forwarding.

**Why It's Necessary**:
ChatGPT uses HTTPS encryption to protect conversations. Without MITM capability, the proxy would only see encrypted gibberish and couldn't capture conversation content.

**How It's Secure**:
- You explicitly trust the proxy by installing its certificate
- The proxy maintains the same level of encryption ChatGPT provides
- Only authorized systems in your organization run the proxy
- Access to the proxy server and data is restricted

**The Trust Model**:
You're trusting your organization's Nexus Proxy the same way you trust your organization's email server, file servers, and network infrastructure. It's part of your corporate IT environment.

### Server-Sent Events (SSE) Streaming

**What It Is**:
SSE is a technology that allows ChatGPT to send responses incrementally, word by word, instead of waiting for the entire response to be generated.

**Why ChatGPT Uses It**:
- Provides a better user experience (you see the answer as it's generated)
- Allows very long responses without timeouts
- Enables real-time interaction

**Nexus Proxy's Challenge**:
The proxy must capture a continuous stream of data chunks and reassemble them into a complete conversation. Each chunk is a JSON-encoded fragment that must be parsed and merged.

**How It's Solved**:
- The proxy detects SSE responses by examining the `Content-Type` header
- It buffers all chunks in memory until the stream ends
- The SSE Chunk Processor parses the JSON format and extracts message text
- Only the complete, assembled conversation is stored

### Authentication Header Injection

**The Problem**:
When you authenticate to the proxy, your username needs to be attached to every AI conversation. But the proxy can't just remember "this IP address is John"—multiple users might share an IP, or you might change IPs.

**The Solution**:
After you authenticate, the proxy injects an `X-Authenticated-User` header into every request you make. This header carries your username through the system.

**Security Measures**:
- The proxy strips the `Proxy-Authorization` header before forwarding requests (your password never leaves the proxy)
- The `X-Authenticated-User` header is only added after successful authentication
- If authentication fails, you get a 407 error before any traffic is allowed through

**What This Means**:
Your username is securely attached to every conversation, enabling accurate tracking without repeatedly prompting you for credentials.

---

## Frequently Asked Questions

**Q: Can I opt out of monitoring?**

A: No. If you're using corporate devices or networks to access AI services for work purposes, monitoring is mandatory for compliance. Personal use on personal devices outside work hours is not monitored.

**Q: What happens if I accidentally enter personal data into ChatGPT?**

A: The conversation will be captured and may trigger a GDPR violation flag. Contact your compliance team immediately to discuss remediation (e.g., deleting the conversation from ChatGPT, notifying affected individuals if necessary).

**Q: How do I know if my conversations are being actively reviewed?**

A: All conversations are stored, but human review typically happens only for:
- Conversations flagged as CRITICAL or HIGH risk by the AI assessment system
- Random audits conducted by compliance teams
- Investigations triggered by other concerns

You may not be notified when your conversations are reviewed unless a violation is found.

**Q: Can I use ChatGPT for work without the proxy?**

A: No. Company policy requires all work-related AI usage to go through Nexus Proxy for compliance monitoring. Bypassing the proxy may result in disciplinary action.

**Q: Does the proxy slow down my ChatGPT experience?**

A: Minimal impact—typically less than 200ms of added latency. ChatGPT will stream responses at nearly the same speed as without the proxy.

**Q: What if I disagree with a risk assessment result?**

A: Contact your compliance team to discuss the assessment. The multi-agent system is highly accurate, but false positives can occur. Your compliance team can review the conversation manually and override the automated assessment if appropriate.

**Q: Can I see my own conversation history?**

A: Yes. Submit a data access request to your data protection officer to receive a copy of all conversations captured under your username.

**Q: What happens to my data if I leave the company?**

A: Your conversations remain in the system for the duration of the retention period (typically 6 months to 2 years). After that, they're deleted according to the retention policy. You can request deletion upon departure, subject to legal/regulatory retention requirements.

**Q: Is my personal ChatGPT account affected?**

A: No. The proxy only captures conversations when you're using it (i.e., when your browser is configured to route through the proxy). Personal use on personal devices with personal accounts is not monitored.

**Q: What if the proxy server goes down?**

A: You won't be able to access ChatGPT or other proxied services until it's restored. Contact IT support. You should not disable the proxy to work around this issue.

---

## Getting Help

If you need assistance with Nexus Proxy:

**Technical Issues** (certificate errors, connection problems, performance issues):
- Contact your IT Help Desk
- Provide error messages, screenshots, and browser version
- Mention "Nexus Proxy" specifically so they route to the right team

**Compliance Questions** (what you can/cannot do, risk assessments, data handling):
- Contact your Compliance Team or Data Protection Officer
- Email: [compliance@yourcompany.com]
- Reference the specific conversation ID if discussing a flagged conversation

**Access Requests** (viewing your data, requesting deletion):
- Submit a formal request to your Data Protection Officer
- Email: [dpo@yourcompany.com]
- Allow 30 days for response

**Security Concerns** (suspected breaches, unauthorized access, suspicious activity):
- Contact your Information Security Team immediately
- Email: [security@yourcompany.com]
- Do not wait—security issues should be reported promptly

**Nexus Proxy Development Team**:
- GitHub Issues: https://github.com/pragmatiqai/nexus-proxy/issues
- Email: andres.gavriljuk@pragmatiqai.com

---

## Glossary

**AI Handling Proxy**: The specialized second-layer proxy (port 8082) that focuses exclusively on capturing and parsing AI conversations

**Authenticated User**: A user who has successfully logged into the proxy with valid credentials

**Buffer**: Temporary storage where the proxy accumulates streaming response chunks before assembling them into a complete conversation

**Certificate Trust**: The process of installing and trusting the Nexus Proxy MITM certificate so your browser allows HTTPS interception

**ChatGPT**: OpenAI's conversational AI system, the primary AI service monitored by Nexus Proxy

**Client IP**: The IP address of the device where the AI conversation originated

**Elasticsearch**: The database system that stores captured conversations for analysis and querying

**HTTPS Interception**: The process of decrypting, reading, and re-encrypting HTTPS traffic to capture conversation content

**MITM (Man-in-the-Middle)**: A proxy that sits between two parties and can read encrypted traffic by establishing separate encrypted connections to each side

**Nexus Portal**: The companion web application that displays captured conversations and provides AI-powered compliance risk assessment

**Primary Proxy**: The first-layer proxy (port 8081) that handles authentication and routes AI traffic to the specialized AI Handling Proxy

**Proxy Authentication**: The process of proving your identity to the proxy using a username and password before being allowed to route traffic

**Request ID**: A unique identifier assigned to each AI conversation for tracking purposes

**Server-Sent Events (SSE)**: A streaming technology that sends data incrementally from server to client, used by ChatGPT to stream responses word-by-word

**SSE Chunk Processor**: The component that parses Server-Sent Events streams and assembles chunks into complete messages

**Streaming Response**: An AI response that arrives word-by-word in real-time rather than all at once after generation completes

**Timestamp**: The date and time when a conversation occurred, captured in ISO 8601 format

**Transparent Proxy**: A proxy that captures data without interrupting or noticeably slowing the user experience

**Two-Layer Architecture**: Nexus Proxy's design using a Primary Proxy for routing and an AI Handling Proxy for specialized AI traffic processing

**Username Injection**: The process of attaching the authenticated user's username to captured conversations via the X-Authenticated-User header

---

**Built with ❤️ by PragmatiqAI**

*Part of the Nexus AI Compliance Ecosystem*

*Last Updated: December 2025*
