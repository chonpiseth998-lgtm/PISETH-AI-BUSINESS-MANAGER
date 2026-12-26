from fastapi import FastAPI
from pydantic import BaseModel, Field
from typing import List, Literal
from datetime import datetime

# Import AI Chat router
from ai_chat import router as ai_chat_router

# Import License System router
from license_system import router as license_router


app = FastAPI(
    title="PISETH AI BUSINESS MANAGER",
    version="6.0.0",
    description="AI Business Manager and License Management API"
)

# Connect AI Chat API
app.include_router(ai_chat_router)

# Connect License System API
app.include_router(license_router)


# ==============================
# BUSINESS ADVISOR MODELS
# ==============================

class IncomeItem(BaseModel):
    title: str = ""
    amount: float = Field(ge=0)
    category: str = "Other"


class ExpenseItem(BaseModel):
    title: str = ""
    amount: float = Field(ge=0)
    category: str = "Other"


class AdvisorRequest(BaseModel):
    language: Literal["km", "en"] = "km"
    incomes: List[IncomeItem] = []
    expenses: List[ExpenseItem] = []


class AdvisorResponse(BaseModel):
    status: str
    language: str
    total_income: float
    total_expense: float
    net_profit: float
    expense_ratio: float
    highest_expense_category: str
    recommendations: List[str]
    generated_at: str


# ==============================
# HOME API
# ==============================

@app.get("/")
def home():
    return {
        "status": "online",
        "project": "PISETH AI BUSINESS MANAGER",
        "version": "6.0.0"
    }


# ==============================
# HEALTH CHECK
# ==============================

@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "AI Business Advisor Backend"
    }


# ==============================
# BUSINESS ADVISOR API
# ==============================

@app.post("/ai/advisor", response_model=AdvisorResponse)
def analyze_business(data: AdvisorRequest):

    total_income = sum(
        item.amount for item in data.incomes
    )

    total_expense = sum(
        item.amount for item in data.expenses
    )

    net_profit = total_income - total_expense

    expense_ratio = (
        total_expense / total_income * 100
        if total_income > 0 else 0
    )

    category_totals = {}

    for item in data.expenses:
        category_totals[item.category] = (
            category_totals.get(item.category, 0)
            + item.amount
        )

    highest_category = (
        max(category_totals, key=category_totals.get)
        if category_totals else "None"
    )

    recommendations = []

    if data.language == "km":

        if total_income == 0:
            recommendations.append(
                "មិនទាន់មានចំណូលទេ។ សូមកត់ត្រាចំណូលអាជីវកម្ម។"
            )

        if net_profit > 0:
            recommendations.append(
                "អាជីវកម្មកំពុងមានប្រាក់ចំណេញ។ បន្តតាមដានលទ្ធផល។"
            )

        elif net_profit < 0:
            recommendations.append(
                "អាជីវកម្មកំពុងខាតបង់។ សូមពិនិត្យចំណាយ និងចំណូលឡើងវិញ។"
            )

        else:
            recommendations.append(
                "ចំណូល និងចំណាយស្មើគ្នា។ គួរពិនិត្យឱកាសបង្កើនប្រាក់ចំណេញ។"
            )

        if expense_ratio > 70:
            recommendations.append(
                "អត្រាចំណាយខ្ពស់ជាង 70% នៃចំណូល។ គួរពិនិត្យចំណាយដែលអាចកាត់បន្ថយបាន។"
            )

        if highest_category != "None":
            recommendations.append(
                f"ប្រភេទចំណាយខ្ពស់បំផុតគឺ {highest_category}។ សូមពិនិត្យប្រភេទនេះជាពិសេស។"
            )

    else:

        if total_income == 0:
            recommendations.append(
                "No income recorded. Please record your business income."
            )

        if net_profit > 0:
            recommendations.append(
                "Your business is profitable. Continue monitoring performance."
            )

        elif net_profit < 0:
            recommendations.append(
                "Your business is operating at a loss. Review income and expenses."
            )

        else:
            recommendations.append(
                "Income and expenses are equal. Look for opportunities to improve profit."
            )

        if expense_ratio > 70:
            recommendations.append(
                "Expenses exceed 70% of income. Review costs that can be reduced."
            )

        if highest_category != "None":
            recommendations.append(
                f"Your highest expense category is {highest_category}. Review this category."
            )

    return AdvisorResponse(
        status="success",
        language=data.language,
        total_income=round(total_income, 2),
        total_expense=round(total_expense, 2),
        net_profit=round(net_profit, 2),
        expense_ratio=round(expense_ratio, 2),
        highest_expense_category=highest_category,
        recommendations=recommendations,
        generated_at=datetime.utcnow().isoformat()
    )
