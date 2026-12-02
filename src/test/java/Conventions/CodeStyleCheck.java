package Conventions;

import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import com.puppycrawl.tools.checkstyle.api.SeverityLevel;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Executes Checkstyle against project Java source files.
 *
 * <p>Reads the sources from the project root ({@code user.dir}), because source files
 * aren't on the classpath; Maven and IntelliJ both start tests there.</p>
 */
final class CodeStyleCheck {

	private CodeStyleCheck() {
		// Prevent instantiation of this class
	}

	/**
	 * Runs Checkstyle on project source and test Java files.
	 *
	 * @return the collected Checkstyle violations
	 */
	static List<String> violations() {
		Path projectRoot = Paths.get(System.getProperty("user.dir"));
		Path configPath = projectRoot.resolve("checkstyle.xml");
		if (!Files.exists(configPath)) {
			throw new IllegalStateException("checkstyle.xml not found; run the tests from the project root");
		}
		List<File> files = findJavaFiles(projectRoot);
		Configuration config;
		try {
			config = ConfigurationLoader.loadConfiguration(configPath.toString(),
			                                               new PropertiesExpander(System.getProperties()));
		} catch (CheckstyleException exception) {
			throw new IllegalStateException("Unable to load checkstyle.xml", exception);
		}
		Checker checker = new Checker();
		ViolationCollector collector = new ViolationCollector();
		try {
			checker.setModuleClassLoader(Checker.class.getClassLoader());
			checker.setCharset("UTF-8");
			checker.setBasedir(projectRoot.toString());
			checker.configure(config);
			checker.addListener(collector);
			checker.process(files);
		} catch (CheckstyleException | UnsupportedEncodingException exception) {
			throw new IllegalStateException("Unable to execute Checkstyle", exception);
		} finally {
			checker.destroy();
		}
		return collector.violations();
	}

	/**
	 * Finds Java source files in the main and test source directories.
	 *
	 * @param projectRoot the project root directory
	 * @return Java source files to check
	 */
	private static List<File> findJavaFiles(Path projectRoot) {
		List<File> files = new ArrayList<>();
		for (String sourceDirectory : List.of("src/main/java", "src/test/java")) {
			Path directory = projectRoot.resolve(sourceDirectory);
			if (!Files.isDirectory(directory)) {
				throw new IllegalStateException("Java source directory not found: " + directory);
			}
			try (Stream<Path> paths = Files.walk(directory)) {
				paths.filter(Files::isRegularFile)
				     .filter(path -> path.toString()
				                         .endsWith(".java"))
				     .sorted()
				     .map(Path::toFile)
				     .forEach(files::add);
			} catch (IOException exception) {
				throw new IllegalStateException("Unable to scan Java source directory: " + directory, exception);
			}
		}
		if (files.isEmpty()) {
			throw new IllegalStateException("No Java files found in source directories");
		}
		return files;
	}

	/**
	 * Collects Checkstyle audit violations.
	 */
	private static final class ViolationCollector implements AuditListener {

		private final List<String> violations = new ArrayList<>();

		/**
		 * Returns an immutable copy of the collected violations.
		 *
		 * @return collected violations
		 */
		List<String> violations() {
			return List.copyOf(violations);
		}

		@Override
		public void addError(AuditEvent event) {
			if (event.getSeverityLevel() == SeverityLevel.IGNORE) {
				return;
			}

			String name = event.getSourceName();
			if (name.endsWith("Check")) {
				name = name.substring(0, name.length() - "Check".length());
			}

			String checkName = name.substring(name.lastIndexOf('.') + 1);
			String location = event.getFileName() + ":" + event.getLine();

			violations.add(location + " " + checkName + ": " + event.getMessage());
		}

		@Override
		public void addException(AuditEvent event, Throwable throwable) {
			throw new IllegalStateException("Checkstyle exception in " + event.getFileName(), throwable);
		}

		@Override
		public void auditStarted(AuditEvent event) {
			// No action is required when an audit starts.
		}

		@Override
		public void auditFinished(AuditEvent event) {
			// No action is required when an audit finishes.
		}

		@Override
		public void fileStarted(AuditEvent event) {
			// No action is required when file processing starts.
		}

		@Override
		public void fileFinished(AuditEvent event) {
			// No action is required when file processing finishes.
		}
	}
}
