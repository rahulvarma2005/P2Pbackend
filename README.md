# PeerLink - P2P File Sharing Application

A peer-to-peer file sharing application that allows users to share files directly between devices using invite codes. Built with Java backend and Next.js frontend.

## Features

- 🚀 Direct peer-to-peer file transfers
- 🔐 Secure invite code system
- 📤 File upload and download capabilities
- 🌐 Web-based user interface
- 🐳 Docker containerization for easy deployment

## Tech Stack

### Backend
- **Java 21** - Core backend language
- **Maven** - Dependency management and build tool
- **Apache Commons IO** - File handling utilities
- **HTTP Server** - Built-in Java HTTP server

### Frontend
- **Next.js 14** - React framework
- **React 18** - UI library
- **TypeScript** - Type-safe JavaScript
- **Tailwind CSS** - Styling
- **Axios** - HTTP client
- **React Dropzone** - File upload interface
- **React Icons** - Icon library

## Project Structure

```
P2Pbackend/
├── src/
│   └── main/
│       └── java/
│           └── org/
│               └── example/
│                   ├── Main.java              # Application entry point
│                   ├── controller/
│                   │   └── FileController.java # HTTP request handlers
│                   ├── service/
│                   │   └── FileSharer.java     # File sharing logic
│                   └── utils/
│                       └── UploadUtils.java    # Upload utilities
├── ui/
│   └── src/
│       ├── app/                # Next.js app directory
│       └── components/         # React components
│           ├── FileUpload.tsx
│           ├── FileDownload.tsx
│           └── InviteCode.tsx
├── docker-compose.yml          # Docker orchestration
├── Dockerfile.backend          # Backend container
└── pom.xml                     # Maven configuration
```

## Prerequisites

- **Java 21** or higher
- **Maven 3.6+**
- **Node.js 18+** and npm
- **Docker** and Docker Compose (for containerized deployment)

## Getting Started

### Option 1: Running with Docker (Recommended)

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd P2Pbackend
   ```

2. **Start the application**
   ```bash
   docker-compose up --build
   ```

3. **Access the application**
   - Frontend UI: http://localhost:3000
   - Backend API: http://localhost:8081

### Option 2: Running Locally

#### Backend

1. **Navigate to project root**
   ```bash
   cd P2Pbackend
   ```

2. **Build the project**
   ```bash
   mvn clean package
   ```

3. **Run the backend**
   ```bash
   mvn exec:java -Dexec.mainClass="org.example.Main"
   ```
   
   Or run directly:
   ```bash
   java -cp target/classes org.example.Main
   ```

   The backend will start on port **8081**.

#### Frontend

1. **Navigate to UI directory**
   ```bash
   cd ui
   ```

2. **Install dependencies**
   ```bash
   npm install
   ```

3. **Run the development server**
   ```bash
   npm run dev
   ```

   The frontend will start on port **3000**.

4. **Build for production**
   ```bash
   npm run build
   npm start
   ```

## Usage

1. **Upload a File**
   - Navigate to http://localhost:3000
   - Drag and drop a file or click to select
   - Receive an invite code upon successful upload

2. **Download a File**
   - Enter the invite code you received
   - Click download to retrieve the shared file

3. **Share Files**
   - Share the invite code with the recipient
   - Files are transferred directly between peers

## API Endpoints

### Backend API (Port 8081)

- `POST /upload` - Upload a file and receive an invite code
- `GET /download?code={inviteCode}` - Download a file using invite code
- `GET /health` - Health check endpoint (if implemented)

## Configuration

### Backend Configuration
- Port: `8081` (configurable in `Main.java`)
- Supported ports range: `49152-65535` (for P2P connections)

### Frontend Configuration
- API URL: Set via `NEXT_PUBLIC_API_URL` environment variable
- Default: `http://localhost:8081`

## Development

### Running Tests
```bash
mvn test
```

### Building the Project
```bash
mvn clean install
```

### Code Style
- Java: Follow standard Java conventions
- TypeScript/React: ESLint configuration included

## Docker Details

### Services
- **backend**: Java application (port 8081)
- **frontend**: Next.js application (port 3000)

### Exposed Ports
- Backend: 8081
- Frontend: 3000
- P2P Range: 49152-65535

## Troubleshooting

### Backend Issues
- **Port already in use**: Change the port in `Main.java` and `docker-compose.yml`
- **Build fails**: Ensure Java 21 and Maven are properly installed

### Frontend Issues
- **Cannot connect to backend**: Check `NEXT_PUBLIC_API_URL` environment variable
- **Dependencies error**: Delete `node_modules` and `package-lock.json`, then run `npm install`

### Docker Issues
- **Container won't start**: Check if ports 3000 or 8081 are already in use
- **Build fails**: Try `docker-compose down` and rebuild with `--no-cache` flag

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

This project is available for educational and personal use.

## Acknowledgments

- Built with Java and Next.js
- Uses Apache Commons for file handling
- Containerized with Docker

## Contact

For questions or support, please open an issue in the repository.

---

**Note**: This is a P2P file sharing application intended for local network use. Ensure proper security measures are in place before deploying to production environments.
