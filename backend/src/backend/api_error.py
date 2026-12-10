from collections.abc import Mapping
from http import HTTPStatus

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel
from starlette.exceptions import HTTPException


class FieldError(BaseModel):
    field: str
    message: str


class ApiErrorBody(BaseModel):
    """Body of every error answer. `code` is stable; clients map it to their own text."""

    status: int
    code: str
    detail: str
    errors: list[FieldError] | None = None


ERROR_RESPONSES: dict[int | str, dict[str, object]] = {
    "default": {
        "description": "Error answer, same shape for every error.",
        "model": ApiErrorBody,
    }
}


class ApiError(HTTPException):
    """Error answer with a stable `code` and an English `detail` for developers."""

    def __init__(
        self, status_code: int, code: str, detail: str, headers: dict[str, str] | None = None
    ) -> None:
        super().__init__(status_code=status_code, detail=detail, headers=headers)
        self.code = code


def problem(body: ApiErrorBody, headers: Mapping[str, str] | None = None) -> JSONResponse:
    """Return `body` as a JSON error answer."""
    return JSONResponse(
        body.model_dump(exclude_none=True), status_code=body.status, headers=headers
    )


def add_error_handlers(app: FastAPI) -> None:
    """Make every error answer of `app` use the one error shape."""

    @app.exception_handler(HTTPException)
    async def answer_http_error(request: Request, error: HTTPException) -> JSONResponse:
        code = error.code if isinstance(error, ApiError) else HTTPStatus(error.status_code).name
        body = ApiErrorBody(status=error.status_code, code=code.lower(), detail=error.detail)
        return problem(body, error.headers)

    @app.exception_handler(RequestValidationError)
    async def answer_invalid_request(
        request: Request, error: RequestValidationError
    ) -> JSONResponse:
        errors = [
            FieldError(field=".".join(str(part) for part in item["loc"]), message=item["msg"])
            for item in error.errors()
        ]
        body = ApiErrorBody(
            status=422, code="invalid_request", detail="The request is not valid.", errors=errors
        )
        return problem(body)

    @app.exception_handler(Exception)
    async def answer_unexpected_error(request: Request, error: Exception) -> JSONResponse:
        body = ApiErrorBody(status=500, code="internal_error", detail="Internal server error.")
        return problem(body)
