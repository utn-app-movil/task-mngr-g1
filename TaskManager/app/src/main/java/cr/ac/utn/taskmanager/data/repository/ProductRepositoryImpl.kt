package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.ProductApiService
import cr.ac.utn.taskmanager.data.remote.apiResult
import cr.ac.utn.taskmanager.data.remote.requireData
import cr.ac.utn.taskmanager.data.remote.requireSuccess
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.repository.IProductRepository

class ProductRepositoryImpl(private val apiService: ProductApiService) : IProductRepository {
    override suspend fun getProducts(): Result<List<Product>> = apiResult {
        apiService.getProducts().requireData()
    }

    override suspend fun getProductById(id: Int): Result<Product?> = apiResult {
        val response = apiService.getProductById(id)
        if (response.code() == 404) null else response.requireData()
    }

    override suspend fun createProduct(product: Product): Result<Product?> = apiResult {
        apiService.createProduct(product).requireData()
    }

    override suspend fun updateProduct(id: Int, product: Product): Result<Product?> = apiResult {
        apiService.updateProduct(id, product).requireData()
    }

    override suspend fun deleteProduct(id: Int): Result<Boolean> = apiResult {
        apiService.deleteProduct(id).requireSuccess()
        true
    }
}
