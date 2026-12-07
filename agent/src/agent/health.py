from typing import TypedDict

from langgraph.graph import END, START, StateGraph


class HealthState(TypedDict):
    status: str


def ping(state: HealthState) -> HealthState:
    return {"status": "ok"}


def check_health() -> str:
    """Build and run a one-node graph in-process and return its status."""
    graph = StateGraph(HealthState)
    graph.add_node("ping", ping)
    graph.add_edge(START, "ping")
    graph.add_edge("ping", END)
    result = graph.compile().invoke({"status": ""})
    return str(result["status"])
