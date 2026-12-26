
import json
import os
import urllib.request
import urllib.error

from typing import Literal, Optional
from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field

router = APIRouter()


class AIChatRequest(BaseModel):
    language: Literal["km", "en"] = "km"
    message: str = Field(min_length=1, max_length=3000)
    business_context: Optional[str] = Field(
        default=None,
        max_length=5000
    )


@router.post("/ai/chat")
def ai_chat(data: AIChatRequest):

    api_key = os.getenv("OPENAI_API_KEY")

    if not api_key:
        raise HTTPException(
            status_code=503,
            detail="OpenAI API key is not configured."
        )

    language_instruction = (
        "Always answer in Khmer language."
        if data.language == "km"
        else "Always answer in English."
    )

    instructions = f"""
You are PISETH AI Business Advisor.

Your role:
- Help small and medium businesses.
- Analyze income, expenses and profit.
- Identify business risks.
- Suggest practical improvements.
- Explain financial information clearly.
- Never invent business figures.
- Never claim to be a licensed financial advisor.

{language_instruction}

Use simple, professional language.
Give practical recommendations.
"""

    prompt = data.message

    if data.business_context:
        prompt += (
            "\n\nBusiness information:\n"
            + data.business_context
        )

    payload = {
        "model": "gpt-6-luna",
        "instructions": instructions,
        "input": prompt,
        "max_output_tokens": 700
    }

    request = urllib.request.Request(
        "https://api.openai.com/v1/responses",
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_key}"
        },
        method="POST"
    )

    try:
        with urllib.request.urlopen(
            request,
            timeout=45
        ) as response:
            result = json.loads(
                response.read().decode("utf-8")
            )

        answer_parts = []

        for item in result.get("output", []):
            if item.get("type") == "message":
                for content in item.get("content", []):
                    if content.get("type") == "output_text":
                        answer_parts.append(
                            content.get("text", "")
                        )

        answer = "\n".join(answer_parts).strip()

        if not answer:
            raise HTTPException(
                status_code=502,
                detail="AI returned an empty response."
            )

        return {
            "status": "success",
            "answer": answer,
            "model": "gpt-6-luna"
        }

    except urllib.error.HTTPError as error:
        raise HTTPException(
            status_code=502,
            detail=f"OpenAI API error: HTTP {error.code}"
        )

    except urllib.error.URLError:
        raise HTTPException(
            status_code=502,
            detail="Unable to connect to OpenAI API."
        )

    except TimeoutError:
        raise HTTPException(
            status_code=504,
            detail="AI request timed out."
        )
