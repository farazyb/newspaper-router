from agent.health import check_health


def test_health_check_runs_graph_and_reports_ok() -> None:
    assert check_health() == "ok"
