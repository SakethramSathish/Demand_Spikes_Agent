# Demand Spike Agent

A Java-based simulation and monitoring project that detects and logs demand spikes in a cloud resource scenario. It uses CloudSim Plus for cloud simulation, SLF4J for logging, and custom machine learning models (autoencoder, k-means, ensemble predictor) for anomaly detection and forecast-based scaling decisions.

## Key Features

- Demand spike detection and anomaly monitoring
- CloudSim Plus simulation orchestration
- Pluggable model architecture: Autoencoder, KMeans, Ensemble
- CSV-based history and metrics logging
- Flexible model configuration and timer-driven monitoring

## Repository Structure

- `pom.xml` - Maven project configuration
- `src/main/java/org/autonomous/` - Java source code
  - `AppHistoryLogger.java` - persistent simulation history logger
  - `CSVLogger.java` - flat-file metrics logger
  - `FeatureBuilder.java` - feature engineering for model input
  - `MainSimulation.java` - entrypoint when executing project
  - `MetricConfig.java` - metric and threshold configuration
  - `MetricMonitor.java` - metrics collection and spike detection
  - `agent/AutonomousAgent.java` - decision agent for workload scaling
  - `models/` - anomaly and forecasting models

## Requirements

- Java 21 (LTS) or newer
- Maven 3.6+ or newer

## Build and Run

1. Clone the repository:

```bash
git clone https://github.com/<your-org>/<your-repo>.git
cd Demand-Spike-Agent-main
```

2. Build with Maven:

```bash
mvn clean package
```

3. Run the simulation (if `MainSimulation` contains a main method):

```bash
mvn exec:java -Dexec.mainClass="org.autonomous.MainSimulation"
```

4. Check output logs and trace files:

- `app_history.csv`
- `metrics.csv`
- console output

## Configuration

- `MetricConfig` controls intervals, thresholds and anomaly parameters.
- Modify constants inside `MetricMonitor`, `AutonomousAgent`, or model constructors for tuning.

## Development

- Add unit tests under `src/test/java` (not present yet)
- Create feature branches and open Pull Requests for code changes

## License

MIT License (or choose your preferred license) 

## Contributing

1. Fork the repository.
2. Create a new topic branch.
3. Submit a Pull Request with a clear description.
