package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.ProductApiService
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.repository.IProductRepository

import cr.ac.utn.taskmanager.data.remote.getErrorMessage
import kotlinx.coroutines.CancellationException

class ProductRepositoryImpl(
    private val apiService: ProductApiService
) : IProductRepository {

    override suspend fun getProducts(): Result<List<Product>> {
        return try {
            val response = apiService.getProducts()
            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()?.data ?: emptyList()
                Result.success(data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProductById(id: Int): Result<Product?> {
        return try {
            val response = apiService.getProductById(id)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createProduct(product: Product): Result<Product?> {
        return try {
            val response = apiService.createProduct(product)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProduct(id: Int, product: Product): Result<Product?> {
        return try {
            val response = apiService.updateProduct(id, product)
            if (response.isSuccessful && response.body()?.data != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteProduct(id)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(Exception(getErrorMessage(response)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
