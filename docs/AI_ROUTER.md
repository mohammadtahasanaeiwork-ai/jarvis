# AI Router

Status: Proposed design; preserve and refactor existing provider integrations after audit.

## Responsibilities
Select an execution provider based on task requirements and user policy. The router is independent of Chat and Voice UI state.

## Keep concepts separate
- Provider: service or runtime.
- Model: concrete model identifier and version.
- Role: task role such as conversation, coding, summarization or classification.
- Capability: supported input/output such as text, image, audio, tools, structured output and streaming.
- Authority: permission to act. A provider or model never grants itself device-action authority.

## Routing inputs
User privacy/cost preferences, task type and required capabilities, network availability, provider health and credentials, local model availability and resource budget, context budget and latency target.

## Policy
- Prefer deterministic local code for simple settings and device-state queries.
- Use local models only when capability, memory and latency are acceptable.
- Use cloud models for stronger reasoning when configured and permitted.
- Never silently send private data to a cloud provider.
- Never expose API keys to prompts, logs or diagnostics.
- Bound timeouts and retries; centralize retry ownership.
- Support cancellation, streaming and explicit fallback reasons.
- Do not substitute model voting for evidence or a human confirmation gate.

## Resource policy
Load large local models lazily. Release resources when no active task requires them, subject to measured reload cost. Do not keep a large model resident for Wake Word. Avoid concurrent ASR/TTS/LLM model loading unless measurements justify it.

## Safety
AI output is untrusted input. Device actions pass deterministic validation, capability checks, permission checks and confirmation gates for consequential or irreversible operations.

## Acceptance
Chat and Voice use shared provider-neutral interfaces. Disabling one channel does not tear down the router. Provider failure, user cancellation and permission failure have distinct outcomes. Diagnostics never expose secrets or private prompts.
