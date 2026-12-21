import { Routes, Route, Navigate } from "react-router-dom";

import Layout from "./components/Layout";
import ProtectedRoute from "./auth/ProtectedRoute";
import Home from "./pages/Home";
import FlowerExhibition from "./pages/FlowerExhibition";
import Registration from "./pages/Registration";
import VerifyOtp from "./pages/VerifyOtp";
import IndividualRegistration from "./pages/IndividualRegistration";
import JudgeDashboard from "./pages/JudgeDashboard";
import AdminDashboard from "./pages/admin/AdminDashboard";

function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Home />} />
        <Route path="/flower-exhibition" element={<FlowerExhibition />} />

        {/* login */}
        <Route path="/register" element={<Registration />} />
        <Route path="/verify-otp" element={<VerifyOtp />} />

        {/* role based areas */}
        <Route
          path="/registration"
          element={<ProtectedRoute roles={["INDIVIDUAL"]}><IndividualRegistration /></ProtectedRoute>}
        />
        <Route
          path="/judge-dashboard"
          element={<ProtectedRoute roles={["JUDGE"]}><JudgeDashboard /></ProtectedRoute>}
        />
        <Route
          path="/admin"
          element={<ProtectedRoute roles={["ADMIN"]}><AdminDashboard /></ProtectedRoute>}
        />

        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}

export default App;
